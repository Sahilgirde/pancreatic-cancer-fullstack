"""REST API Server for Pancreatic Cancer AI Inference.

Supports FastAPI/Uvicorn when installed, and seamlessly falls back to Python's
standard-library ThreadingHTTPServer so it runs out of the box in any venv.
"""

import base64
import io
import json
import logging
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any, Dict

from PIL import Image

from app.ct_validator import validate_ct_scan
from app.model_service import PancreaticInferenceService

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s - %(message)s",
)
logger = logging.getLogger("ai_service.api")

_service: PancreaticInferenceService | None = None


def get_service() -> PancreaticInferenceService:
    global _service
    if _service is None:
        _service = PancreaticInferenceService()
    return _service


def _decode_image_from_payload(payload: Dict[str, Any]) -> Image.Image:
    image_b64 = payload.get("image_base64", "")
    if "," in image_b64:
        image_b64 = image_b64.split(",", 1)[1]
    raw_bytes = base64.b64decode(image_b64)
    return Image.open(io.BytesIO(raw_bytes))


try:
    from fastapi import FastAPI, File, Form, HTTPException, UploadFile
    from fastapi.middleware.cors import CORSMiddleware
    from pydantic import BaseModel

    FASTAPI_AVAILABLE = True

    class Base64ImageRequest(BaseModel):
        image_base64: str
        filename: str = "scan.png"
        skip_validation: bool = False

    app = FastAPI(
        title="Pancreatic Cancer Quantum-CNN Inference API",
        version="1.0.0",
        description="PyTorch ResNet18 + PennyLane Quantum Layer REST API",
    )
    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_methods=["*"],
        allow_headers=["*"],
    )

    @app.on_event("startup")
    def _startup() -> None:
        get_service()

    @app.get("/health")
    def health() -> Dict[str, Any]:
        info = get_service().get_model_info()
        return {**info, "status": "UP", "service": "pancreatic-ai-inference"}

    @app.get("/api/v1/model-info")
    def model_info() -> Dict[str, Any]:
        return get_service().get_model_info()

    @app.post("/api/v1/validate")
    async def validate_upload(file: UploadFile = File(...)) -> Dict[str, Any]:
        content = await file.read()
        try:
            image = Image.open(io.BytesIO(content))
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid image file: {exc}") from exc
        return validate_ct_scan(image)

    @app.post("/api/v1/validate-base64")
    def validate_base64(req: Base64ImageRequest) -> Dict[str, Any]:
        try:
            image = _decode_image_from_payload(req.model_dump())
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid base64 image: {exc}") from exc
        return validate_ct_scan(image)

    @app.post("/api/v1/predict")
    async def predict_upload(
        file: UploadFile = File(...),
        skip_validation: bool = Form(False),
    ) -> Dict[str, Any]:
        content = await file.read()
        try:
            image = Image.open(io.BytesIO(content))
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid image file: {exc}") from exc
        return get_service().predict(image, skip_validation=skip_validation)

    @app.post("/api/v1/predict-base64")
    def predict_base64(req: Base64ImageRequest) -> Dict[str, Any]:
        try:
            image = _decode_image_from_payload(req.model_dump())
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid base64 image: {exc}") from exc
        return get_service().predict(image, skip_validation=req.skip_validation)

except Exception:
    FASTAPI_AVAILABLE = False
    app = None


class StdlibAIRequestHandler(BaseHTTPRequestHandler):
    """Zero-dependency HTTP/JSON handler compatible with Spring Boot RestClient."""

    def _send_json(self, status_code: int, body: Dict[str, Any]) -> None:
        raw = json.dumps(body).encode("utf-8")
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(raw)

    def do_OPTIONS(self) -> None:
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.end_headers()

    def do_GET(self) -> None:
        if self.path == "/health":
            info = get_service().get_model_info()
            self._send_json(200, {**info, "status": "UP", "service": "pancreatic-ai-inference"})
        elif self.path == "/api/v1/model-info":
            self._send_json(200, get_service().get_model_info())
        else:
            self._send_json(404, {"error": "Not found"})

    def _read_body(self) -> bytes:
        transfer_encoding = self.headers.get("Transfer-Encoding", "").lower()
        if "chunked" in transfer_encoding:
            chunks = []
            while True:
                size_line = self.rfile.readline().split(b";", 1)[0].strip()
                if not size_line:
                    break
                chunk_size = int(size_line, 16)
                if chunk_size == 0:
                    # Consume trailing headers/CRLF after final chunk
                    while True:
                        trailer = self.rfile.readline()
                        if trailer in (b"\r\n", b"\n", b""):
                            break
                    break
                chunks.append(self.rfile.read(chunk_size))
                self.rfile.read(2)  # Consume CRLF after chunk data
            return b"".join(chunks)

        length = int(self.headers.get("Content-Length", "0"))
        return self.rfile.read(length) if length > 0 else b"{}"

    def do_POST(self) -> None:
        body = self._read_body()
        content_type = self.headers.get("Content-Type", "")

        try:
            if "application/json" in content_type:
                payload = json.loads(body.decode("utf-8"))
                image = _decode_image_from_payload(payload)
                skip_validation = bool(payload.get("skip_validation", False))
            else:
                image = Image.open(io.BytesIO(body))
                skip_validation = False
        except Exception as exc:
            self._send_json(400, {"success": False, "error": True, "error_message": f"Invalid image payload: {exc}"})
            return

        if self.path in ("/api/v1/validate", "/api/v1/validate-base64"):
            self._send_json(200, validate_ct_scan(image))
        elif self.path in ("/api/v1/predict", "/api/v1/predict-base64"):
            self._send_json(200, get_service().predict(image, skip_validation=skip_validation))
        else:
            self._send_json(404, {"error": "Not found"})

    def log_message(self, format: str, *args: Any) -> None:
        logger.info("%s - %s", self.address_string(), format % args)


def run_server() -> None:
    host = os.environ.get("AI_SERVICE_HOST", "0.0.0.0")
    port = int(os.environ.get("AI_SERVICE_PORT", "8000"))
    get_service()  # Eagerly load PyTorch + PennyLane model before accepting traffic
    if FASTAPI_AVAILABLE:
        import uvicorn  # type: ignore

        logger.info("Starting FastAPI AI service on http://%s:%d", host, port)
        uvicorn.run(app, host=host, port=port)
    else:
        server = ThreadingHTTPServer((host, port), StdlibAIRequestHandler)
        logger.info("Starting ThreadingHTTPServer AI service on http://%s:%d", host, port)
        server.serve_forever()


if __name__ == "__main__":
    run_server()

