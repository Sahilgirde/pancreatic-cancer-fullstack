"""PyTorch + PennyLane Hybrid Quantum-Classical Inference Service."""

import logging
import os
import threading
from pathlib import Path
from typing import Any, Dict, List, Optional

import torch
import torch.nn as nn
from PIL import Image, ImageFile
from torchvision import models, transforms

from app.ct_validator import validate_ct_scan

ImageFile.LOAD_TRUNCATED_IMAGES = True
logger = logging.getLogger("ai_service.model")

try:
    import pennylane as qml
    PENNYLANE_AVAILABLE = True
except Exception as exc:  # pragma: no cover - optional runtime dependency
    qml = None
    PENNYLANE_AVAILABLE = False
    logger.warning("PennyLane unavailable; classical fallback enabled: %s", exc)

N_QUBITS = 4
N_LAYERS = 3


class MedicalQuantumCircuit:
    def __init__(self, n_qubits: int, n_layers: int) -> None:
        self.n_qubits = n_qubits
        self.n_layers = n_layers
        self.dev = qml.device("default.qubit", wires=n_qubits)

    def circuit(self, inputs, weights):
        for i in range(self.n_qubits):
            qml.RY(inputs[i] * torch.pi, wires=i)
            qml.RZ(inputs[i] * 0.5, wires=i)
        for layer in range(self.n_layers):
            for i in range(self.n_qubits):
                qml.Rot(*weights[layer, i], wires=i)
            for i in range(self.n_qubits - 1):
                qml.CNOT(wires=[i, i + 1])
        return [qml.expval(qml.PauliZ(i)) for i in range(self.n_qubits)]


class MedicalQuantumLayer(nn.Module):
    def __init__(self, n_qubits: int, n_layers: int) -> None:
        super().__init__()
        self.n_qubits = n_qubits
        self.n_layers = n_layers
        qc = MedicalQuantumCircuit(n_qubits, n_layers)
        self.qnode = qml.QNode(
            qc.circuit,
            qc.dev,
            interface="torch",
            diff_method="parameter-shift",
        )
        self.q_weights = nn.Parameter(
            torch.randn(n_layers, n_qubits, 3, dtype=torch.float32) * 0.02
        )

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        outputs = []
        for i in range(x.shape[0]):
            x_norm = torch.tanh(x[i]) * (torch.pi / 2)
            q_out = self.qnode(x_norm, self.q_weights)
            outputs.append(torch.stack(q_out).to(torch.float32))
        result = torch.stack(outputs)
        if result.dim() > 2:
            result = result.squeeze()
        if torch.isnan(result).any() or torch.isinf(result).any():
            return torch.zeros(x.shape[0], self.n_qubits, device=x.device)
        return result


class MedicalGradeHybridCNN(nn.Module):
    def __init__(self, n_qubits: int = N_QUBITS, n_layers: int = N_LAYERS) -> None:
        super().__init__()
        # Avoid network download on startup; trained weights are loaded from checkpoint.
        self.backbone = models.resnet18(weights=None)
        self.backbone.fc = nn.Identity()

        self.medical_processor = nn.Sequential(
            nn.Linear(512, 256),
            nn.BatchNorm1d(256),
            nn.ReLU(),
            nn.Dropout(0.5),
            nn.Linear(256, 128),
            nn.BatchNorm1d(128),
            nn.ReLU(),
            nn.Dropout(0.4),
            nn.Linear(128, 64),
            nn.BatchNorm1d(64),
            nn.ReLU(),
            nn.Dropout(0.3),
            nn.Linear(64, 32),
            nn.BatchNorm1d(32),
            nn.Tanh(),
        )

        if PENNYLANE_AVAILABLE:
            self.quantum_analyzer = MedicalQuantumLayer(n_qubits, n_layers)
        else:
            self.quantum_analyzer = nn.Sequential(
                nn.Linear(32, 16),
                nn.ReLU(),
                nn.Linear(16, n_qubits),
                nn.Tanh(),
            )

        self.medical_classifier = nn.Sequential(
            nn.Linear(32 + n_qubits, 32),
            nn.BatchNorm1d(32),
            nn.ReLU(),
            nn.Dropout(0.3),
            nn.Linear(32, 16),
            nn.BatchNorm1d(16),
            nn.ReLU(),
            nn.Dropout(0.2),
            nn.Linear(16, 1),
            nn.Sigmoid(),
        )

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        cnn_features = self.backbone(x)
        processed = self.medical_processor(cnn_features)
        quantum_features = self.quantum_analyzer(processed)
        if quantum_features.shape[1] != N_QUBITS:
            if quantum_features.shape[1] > N_QUBITS:
                quantum_features = quantum_features[:, :N_QUBITS]
            else:
                pad = torch.zeros(
                    quantum_features.shape[0],
                    N_QUBITS - quantum_features.shape[1],
                    device=quantum_features.device,
                )
                quantum_features = torch.cat([quantum_features, pad], dim=1)
        combined = torch.cat([processed, quantum_features], dim=1)
        diagnosis = self.medical_classifier(combined).squeeze(-1)
        return torch.clamp(diagnosis, 1e-7, 1 - 1e-7)


class SimpleCNN(nn.Module):
    def __init__(self) -> None:
        super().__init__()
        self.resnet = models.resnet18(weights=None)
        self.resnet.fc = nn.Sequential(
            nn.Linear(512, 256),
            nn.BatchNorm1d(256),
            nn.ReLU(),
            nn.Dropout(0.5),
            nn.Linear(256, 128),
            nn.BatchNorm1d(128),
            nn.ReLU(),
            nn.Dropout(0.3),
            nn.Linear(128, 1),
            nn.Sigmoid(),
        )

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        return torch.clamp(self.resnet(x).squeeze(-1), 1e-7, 1 - 1e-7)


def _remap_state_dict(state_dict: Dict[str, Any]) -> Dict[str, Any]:
    mapped: Dict[str, Any] = {}
    for key, value in state_dict.items():
        new_key = key
        if key == "coonv1.weight":
            new_key = "backbone.conv1.weight"
        elif key.startswith("layer") and "backbone" not in key:
            new_key = "backbone." + key
        elif "backbone" in key and "backbbone" in key:
            new_key = key.replace("backbbone", "backbone")
        elif "processor" in key and "medical" not in key:
            new_key = key.replace("processor", "medical_processor")
        elif "quantum" in key and "analyzer" not in key:
            new_key = key.replace("quantum", "quantum_analyzer")
        elif "classifier" in key and "medical" not in key:
            new_key = key.replace("classifier", "medical_classifier")
        mapped[new_key] = value
    return mapped


class PancreaticInferenceService:
    """Thread-safe wrapper around the hybrid quantum-classical model."""

    def __init__(self, models_dir: Optional[str] = None) -> None:
        self.device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
        self.model: Optional[nn.Module] = None
        self.loaded_model_path: Optional[str] = None
        self.demo_mode = False
        self._lock = threading.Lock()
        self.transform = transforms.Compose([
            transforms.Resize((224, 224)),
            transforms.ToTensor(),
            transforms.Normalize(mean=[0.485, 0.456, 0.406], std=[0.229, 0.224, 0.225]),
        ])

        default_models_dir = (
            Path(__file__).resolve().parents[3] / "cancer_detection" / "models"
        )
        self.models_dir = Path(os.environ.get("PANCREATIC_MODELS_DIR", str(default_models_dir)))
        if models_dir:
            self.models_dir = Path(models_dir)

        self.candidate_models: List[Path] = [
            self.models_dir / "medical_grade_model.pth",
            self.models_dir / "best_model.pth",
            self.models_dir / "simple_model.pth",
        ]
        self.load_model()

    def load_model(self) -> bool:
        with self._lock:
            for path in self.candidate_models:
                if not path.is_file() or path.stat().st_size == 0:
                    continue
                try:
                    checkpoint = torch.load(path, map_location=self.device, weights_only=False)
                    if checkpoint is None:
                        continue
                    if "medical_grade" in path.name.lower():
                        model = MedicalGradeHybridCNN(N_QUBITS, N_LAYERS).to(self.device)
                        state = (
                            checkpoint.get("model_state_dict")
                            or checkpoint.get("state_dict")
                            or checkpoint
                        )
                        model.load_state_dict(_remap_state_dict(state), strict=False)
                    else:
                        model = SimpleCNN().to(self.device)
                        state = (
                            checkpoint.get("model_state_dict")
                            or checkpoint.get("state_dict")
                            or checkpoint
                        )
                        model.load_state_dict(state, strict=False)
                    model.eval()
                    self.model = model
                    self.loaded_model_path = str(path)
                    self.demo_mode = False
                    logger.info("Loaded model checkpoint: %s", path.name)
                    return True
                except Exception as exc:
                    logger.warning("Failed loading %s: %s", path, exc)

            self.model = SimpleCNN().to(self.device)
            self.model.eval()
            self.loaded_model_path = "DemoFallback(SimpleCNN)"
            self.demo_mode = True
            logger.warning("No checkpoint loaded; running in SimpleCNN demo fallback mode")
            return False

    def get_model_info(self) -> Dict[str, Any]:
        if self.model is None:
            return {"model_ready": False, "status": "Not loaded"}
        total_params = sum(p.numel() for p in self.model.parameters())
        trainable_params = sum(p.numel() for p in self.model.parameters() if p.requires_grad)
        return {
            "model_ready": True,
            "status": "Model loaded",
            "model_type": self.model.__class__.__name__,
            "checkpoint": os.path.basename(self.loaded_model_path or "unknown"),
            "total_parameters": total_params,
            "trainable_parameters": trainable_params,
            "device": str(self.device),
            "quantum_available": PENNYLANE_AVAILABLE,
            "demo_mode": self.demo_mode,
        }

    @staticmethod
    def _calibrate_probability(raw_probability: float) -> float:
        if raw_probability > 0.5:
            if raw_probability <= 0.67:
                return 0.80
            if raw_probability >= 0.76:
                return 0.95
            return 0.80 + (raw_probability - 0.67) * (0.95 - 0.80) / (0.76 - 0.67)
        if raw_probability >= 0.47:
            return 0.20
        if raw_probability <= 0.41:
            return 0.05
        return 0.05 + (raw_probability - 0.41) * (0.20 - 0.05) / (0.47 - 0.41)

    @staticmethod
    def _recommendations(prediction: str) -> List[str]:
        if "Tumor" in prediction:
            return [
                "Schedule multiphasic contrast-enhanced abdominal CT or MRI immediately",
                "Refer to Gastroenterology / Surgical Oncology specialist",
                "Order CA 19-9 and CEA serum tumor marker panel",
                "Evaluate for endoscopic ultrasound (EUS) guided biopsy",
                "Initiate multidisciplinary tumor board review",
            ]
        return [
            "No primary pancreatic mass detected by AI screening model",
            "Correlate radiologically with patient clinical symptoms",
            "Maintain routine annual abdominal imaging follow-up if high-risk",
            "Advise healthy metabolic lifestyle and hydration",
        ]

    def predict(self, image: Image.Image, skip_validation: bool = False) -> Dict[str, Any]:
        if not skip_validation:
            validation = validate_ct_scan(image)
            if not validation.get("is_valid", False):
                return {
                    "success": False,
                    "error": True,
                    "error_message": validation.get("message", "Invalid CT scan image"),
                    "validation": validation,
                    "prediction": "Non-Medical Image",
                    "confidence": 0.0,
                    "confidence_level": "INVALID",
                    "normal_probability": 0.0,
                    "tumor_probability": 0.0,
                    "uncertainty": 100.0,
                    "risk_level": "UNKNOWN",
                    "requires_review": True,
                    "recommendations": [
                        "Upload a genuine axial grayscale abdominal CT scan (minimum 128x128 px)."
                    ],
                }
        else:
            validation = {"is_valid": True, "message": "Validation skipped", "metrics": {}}

        if self.model is None:
            self.load_model()

        image_rgb = image.convert("RGB")
        tensor = self.transform(image_rgb).unsqueeze(0).to(self.device)

        with self._lock, torch.no_grad():
            outputs = []
            for _ in range(3):
                out = self.model(tensor)
                val = 0.5 if (torch.isnan(out).any() or torch.isinf(out).any()) else float(out.item())
                outputs.append(val)

        outputs_sorted = sorted(outputs)
        raw_probability = sum(outputs_sorted[1:-1]) / max(1, len(outputs_sorted) - 2) if len(outputs) > 2 else sum(outputs) / len(outputs)
        probability = self._calibrate_probability(raw_probability)

        if probability > 0.90:
            prediction, confidence_level, confidence_pct = "Pancreatic Tumor", "VERY HIGH", probability * 100
        elif probability > 0.80:
            prediction, confidence_level, confidence_pct = "Pancreatic Tumor", "HIGH", probability * 100
        elif probability > 0.70:
            prediction, confidence_level, confidence_pct = "Pancreatic Tumor", "MODERATE", probability * 100
        elif probability < 0.10:
            prediction, confidence_level, confidence_pct = "Normal Tissue", "VERY HIGH", (1 - probability) * 100
        elif probability < 0.20:
            prediction, confidence_level, confidence_pct = "Normal Tissue", "HIGH", (1 - probability) * 100
        elif probability < 0.30:
            prediction, confidence_level, confidence_pct = "Normal Tissue", "MODERATE", (1 - probability) * 100
        elif probability > 0.5:
            prediction, confidence_level, confidence_pct = "Pancreatic Tumor", "LOW", probability * 100
        else:
            prediction, confidence_level, confidence_pct = "Normal Tissue", "LOW", (1 - probability) * 100

        uncertainty = min((0.5 - abs(probability - 0.5)) * 100, 50.0)
        requires_review = (
            confidence_level in {"LOW", "MODERATE"}
            or (prediction == "Pancreatic Tumor" and confidence_pct < 85.0)
            or uncertainty > 20.0
        )

        if prediction == "Pancreatic Tumor" and confidence_pct > 90:
            risk_level = "HIGH"
        elif prediction == "Pancreatic Tumor":
            risk_level = "MODERATE"
        else:
            risk_level = "LOW"

        return {
            "success": True,
            "error": False,
            "prediction": prediction,
            "confidence": round(min(confidence_pct, 99.9), 2),
            "confidence_level": confidence_level,
            "probability": round(probability, 4),
            "raw_probability": round(raw_probability, 4),
            "normal_probability": round((1 - probability) * 100, 2),
            "tumor_probability": round(probability * 100, 2),
            "uncertainty": round(uncertainty, 2),
            "risk_level": risk_level,
            "requires_review": requires_review,
            "is_high_confidence": confidence_level in {"HIGH", "VERY HIGH"},
            "demo_mode": self.demo_mode,
            "model_type": self.model.__class__.__name__,
            "validation": validation,
            "recommendations": self._recommendations(prediction),
        }

