"""CT scan image validation with OpenCV and SciPy/NumPy fallback."""

from typing import Any, Dict
import numpy as np
from PIL import Image
from scipy import ndimage

try:
    import cv2  # type: ignore
    CV2_AVAILABLE = True
except ImportError:
    cv2 = None
    CV2_AVAILABLE = False


def _gaussian_blur(gray: np.ndarray, sigma: float = 1.0) -> np.ndarray:
    if CV2_AVAILABLE:
        return cv2.GaussianBlur(gray, (3, 3), 0)
    return ndimage.gaussian_filter(gray.astype(np.float64), sigma=sigma)


def _edge_density(gray_blur: np.ndarray) -> float:
    h, w = gray_blur.shape[:2]
    if CV2_AVAILABLE:
        edges = cv2.Canny(gray_blur.astype(np.uint8), 40, 120)
        return float(np.sum(edges > 0) / (h * w))
    gx = ndimage.sobel(gray_blur.astype(np.float64), axis=1)
    gy = ndimage.sobel(gray_blur.astype(np.float64), axis=0)
    mag = np.hypot(gx, gy)
    return float(np.sum(mag > 45.0) / (h * w))


def _laplacian_variance(gray: np.ndarray) -> float:
    if CV2_AVAILABLE:
        return float(cv2.Laplacian(gray, cv2.CV_64F).var())
    lap = ndimage.laplace(gray.astype(np.float64))
    return float(np.var(lap))


def _has_circular_anatomy(gray_blur: np.ndarray, h: int, w: int) -> bool:
    if CV2_AVAILABLE:
        circles = cv2.HoughCircles(
            gray_blur.astype(np.uint8),
            cv2.HOUGH_GRADIENT,
            dp=1.0,
            minDist=max(1, h // 2),
            param1=50,
            param2=20,
            minRadius=int(w * 0.15),
            maxRadius=int(w * 0.7),
        )
        return circles is not None
    # Fallback radial symmetry / dark exterior check typical of axial CT scans
    border = np.concatenate([
        gray_blur[0, :],
        gray_blur[-1, :],
        gray_blur[:, 0],
        gray_blur[:, -1],
    ])
    center = gray_blur[h // 4 : (3 * h) // 4, w // 4 : (3 * w) // 4]
    return float(np.mean(center)) > float(np.mean(border)) + 10.0


def validate_ct_scan(image: Image.Image) -> Dict[str, Any]:
    """Validate whether an uploaded image resembles a medical CT scan."""
    try:
        img = image.convert("RGB")
        arr = np.array(img)
        h, w = arr.shape[:2]

        if h < 128 or w < 128:
            return {
                "is_valid": False,
                "message": f"Image dimensions too small ({w}x{h}); minimum 128x128 required.",
                "metrics": {"width": w, "height": h},
            }

        gray = np.dot(arr[..., :3], [0.299, 0.587, 0.114]).astype(np.float64)
        gray_blur = _gaussian_blur(gray)

        arr_float = arr / 255.0
        avg_std = float(np.mean(np.std(arr_float, axis=(0, 1))))
        # Check channel divergence (true grayscale CT scans have low inter-channel difference)
        rg_diff = float(np.mean(np.abs(arr_float[..., 0] - arr_float[..., 1])))
        gb_diff = float(np.mean(np.abs(arr_float[..., 1] - arr_float[..., 2])))
        is_grayscale = avg_std < 0.28 and rg_diff < 0.08 and gb_diff < 0.08

        if not is_grayscale:
            return {
                "is_valid": False,
                "message": "Image appears too colorful for a standard grayscale CT scan.",
                "metrics": {"grayscale_std": round(avg_std, 3)},
            }

        mean_intensity = float(np.mean(gray))
        std_intensity = float(np.std(gray))
        if mean_intensity < 5 or mean_intensity > 250 or std_intensity < 8:
            return {
                "is_valid": False,
                "message": "Image contrast or brightness is outside acceptable CT scan ranges.",
                "metrics": {
                    "mean_intensity": round(mean_intensity, 2),
                    "std_intensity": round(std_intensity, 2),
                },
            }

        hist, _ = np.histogram(gray.flatten(), bins=256, range=(0, 256))
        hist_norm = hist / max(1, np.sum(hist))
        smooth_hist = ndimage.gaussian_filter1d(hist_norm, sigma=3.0)
        peaks = int(
            np.sum(
                (smooth_hist[1:-1] > smooth_hist[:-2])
                & (smooth_hist[1:-1] > smooth_hist[2:])
                & (smooth_hist[1:-1] > 0.001)
            )
        )
        if peaks > 40:
            return {
                "is_valid": False,
                "message": "Image histogram is too noisy for a diagnostic CT scan.",
                "metrics": {"histogram_peaks": peaks},
            }

        edge_density = _edge_density(gray_blur)
        has_circle = _has_circular_anatomy(gray_blur, h, w)
        if not has_circle and edge_density < 0.0025:
            return {
                "is_valid": False,
                "message": "No recognizable anatomical CT scan structure detected.",
                "metrics": {"edge_density": round(edge_density, 4)},
            }

        lap_var = _laplacian_variance(gray)
        if lap_var < 8 or lap_var > 4500:
            return {
                "is_valid": False,
                "message": "Image texture granularity does not match CT imaging.",
                "metrics": {"laplacian_var": round(lap_var, 2)},
            }

        is_ct_like = (
            is_grayscale
            and 15 < mean_intensity < 240
            and 8 < std_intensity < 110
            and (has_circle or edge_density > 0.002)
        )

        return {
            "is_valid": bool(is_ct_like),
            "message": "CT scan validation passed" if is_ct_like else "Image failed CT scan validation",
            "metrics": {
                "width": w,
                "height": h,
                "mean_intensity": round(mean_intensity, 2),
                "std_intensity": round(std_intensity, 2),
                "laplacian_var": round(lap_var, 2),
                "edge_density": round(edge_density, 4),
                "histogram_peaks": peaks,
                "circular_anatomy": bool(has_circle),
                "opencv_used": CV2_AVAILABLE,
            },
        }
    except Exception as exc:
        return {
            "is_valid": False,
            "message": f"CT validation error: {exc}",
            "metrics": {},
        }

