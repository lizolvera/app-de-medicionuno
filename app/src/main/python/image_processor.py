import cv2
import numpy as np
from typing import Dict

class ImageProcessor:
    def __init__(self, image_path: str):
        """Inicialización optimizada con manejo de límites"""
        self.original_image = self._load_resized_image(image_path)
        self.current_image = self.original_image.copy()
    
        self.current_shape = "Cuadrado"
        # Tamaño inicial al 100% (1.0)
        self.shape_size = 1.0
        self.shape_position = (0.5, 0.5)
    
        self._precompute_resources()

    
    def _load_resized_image(self, image_path: str) -> np.ndarray:
        """Carga y redimensiona la imagen manteniendo relación de aspecto"""
        img = cv2.imread(image_path, cv2.IMREAD_UNCHANGED)
        if img is None:
            raise ValueError("No se pudo cargar la imagen")
            
        if len(img.shape) == 2:
            img = cv2.cvtColor(img, cv2.COLOR_GRAY2BGRA)
        elif img.shape[2] == 3:
            img = cv2.cvtColor(img, cv2.COLOR_BGR2BGRA)
            
        # Redimensionar para pantalla móvil (optimización de memoria)
        target_size = 1024  # 300dp ≈ 1024px en alta densidad
        h, w = img.shape[:2]
        
        if max(h, w) > target_size:
            scale = target_size / max(h, w)
            img = cv2.resize(img, (0, 0), fx=scale, fy=scale, interpolation=cv2.INTER_AREA)
            
        return img
    
    def _precompute_resources(self):
        """Precomputa máscaras para mejor rendimiento"""
        base_size = 256
        self.mask_templates = {
            "Cuadrado": self._create_mask(base_size, "square"),
            "Círculo": self._create_mask(base_size, "circle"),
            "Triángulo": self._create_mask(base_size, "triangle")
        }
    
    def _create_mask(self, size: int, shape: str) -> np.ndarray:
        """Crea máscaras transparentes para visualización"""
        mask = np.zeros((size, size, 4), dtype=np.uint8)
        center = size // 2
        
        if shape == "square":
            cv2.rectangle(mask, (0, 0), (size, size), (255, 255, 255, 100), -1)
        elif shape == "circle":
            cv2.circle(mask, (center, center), center, (255, 255, 255, 100), -1)
        elif shape == "triangle":
            pts = np.array([[center, 0], [size, size], [0, size]])
            cv2.fillPoly(mask, [pts], (255, 255, 255, 100))
            
        return mask
    
    def _get_bounded_position(self):
        """Calcula posición ajustada manteniendo el tamaño completo"""
        h, w = self.current_image.shape[:2]
        # Tamaño máximo posible (mitad del lado más pequeño)
        max_size = min(w, h) * 0.5
        # Aplicar el porcentaje de tamaño (shape_size) al tamaño máximo
        size = int(max_size * self.shape_size)
    
        x = int(w * self.shape_position[0])
        y = int(h * self.shape_position[1])
    
        # Ajustar posición sin cambiar el tamaño
        x = max(size, min(w - size, x))
        y = max(size, min(h - size, y))
    
        return size, x, y
    
    def set_shape(self, shape: str):
        """Cambia la forma de recorte"""
        if shape in self.mask_templates:
            self.current_shape = shape
    
    def set_size(self, size: float):
        """Establece el tamaño del recorte (0.1 a 1.0)"""
        self.shape_size = max(0.1, min(1.0, size))
    
    def set_position(self, x: float, y: float):
        """Establece la posición del recorte (coordenadas 0-1)"""
        self.shape_position = (
            max(0.0, min(1.0, x)),
            max(0.0, min(1.0, y))
        )
    
    def get_preview(self) -> bytes:
        """Genera vista previa con figura completa dentro de límites"""
        size, x, y = self._get_bounded_position()
        
        # Crear overlay transparente
        preview = self.current_image.copy()
        overlay = self.current_image.copy()
        
        # Crear máscara para la figura
        mask = np.zeros(preview.shape[:2], dtype=np.uint8)
        
        if self.current_shape == "Círculo":
            cv2.circle(mask, (x, y), size, 255, -1)
        elif self.current_shape == "Triángulo":
            pts = np.array([[x, y-size], [x+size, y+size], [x-size, y+size]])
            cv2.fillPoly(mask, [pts], 255)
        else:  # Cuadrado
            cv2.rectangle(mask, (x-size, y-size), (x+size, y+size), 255, -1)
        
        # Aplicar overlay semitransparente
        overlay[mask == 255] = [255, 255, 255, 100]
        cv2.addWeighted(preview, 0.7, overlay, 0.3, 0, preview)
        
        # Codificar como JPEG
        _, buffer = cv2.imencode('.jpg', cv2.cvtColor(preview, cv2.COLOR_BGRA2BGR), 
                               [int(cv2.IMWRITE_JPEG_QUALITY), 85])
        return buffer.tobytes()
    
    def crop_image(self) -> bytes:
        """Realiza el recorte manteniendo tamaño completo"""
        size, x, y = self._get_bounded_position()
        
        # Crear máscara binaria
        mask = np.zeros(self.current_image.shape[:2], dtype=np.uint8)
        
        if self.current_shape == "Círculo":
            cv2.circle(mask, (x, y), size, 255, -1)
        elif self.current_shape == "Triángulo":
            pts = np.array([[x, y-size], [x+size, y+size], [x-size, y+size]])
            cv2.fillPoly(mask, [pts], 255)
        else:  # Cuadrado
            cv2.rectangle(mask, (x-size, y-size), (x+size, y+size), 255, -1)
        
        # Aplicar máscara y recortar
        result = cv2.bitwise_and(self.current_image, self.current_image, mask=mask)
        cropped = result[y-size:y+size, x-size:x+size]
        
        # Codificar como PNG sin pérdida
        _, buffer = cv2.imencode('.png', cropped)
        return buffer.tobytes()
    
    def save_image(self, output_path: str):
        """Guarda la imagen recortada en formato PNG"""
        with open(output_path, 'wb') as f:
            f.write(self.crop_image())

# Funciones para integración con Chaquopy
def create_processor(image_path: str) -> ImageProcessor:
    return ImageProcessor(image_path)

def get_preview(processor: ImageProcessor) -> bytes:
    return processor.get_preview()

def crop_image(processor: ImageProcessor) -> bytes:
    return processor.crop_image()