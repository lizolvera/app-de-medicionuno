import cv2
import numpy as np
from android.graphics import Bitmap

def test_opencv():
    return f"OpenCV version: {cv2.__version__}"

def measure_object(image_bytes, width, height, distance_cm, calibration_factor, rotation=0):
    try:
        # Verificar que image_bytes es realmente bytes
        if not isinstance(image_bytes, (bytes, bytearray)):
            print(f"Error: Se esperaban bytes, se recibió {type(image_bytes)}")
            return [0.0, 0.0]
        
        # Calcular tamaño esperado para NV21
        expected_size = int(width * height * 1.5)
        print(f"Tamaño recibido: {len(image_bytes)}, Esperado: {expected_size}")
        
        # Si el buffer es más pequeño, completar con ceros
        if len(image_bytes) < expected_size:
            print("Ajustando tamaño del buffer...")
            image_bytes += bytes(expected_size - len(image_bytes))
        elif len(image_bytes) > expected_size:
            image_bytes = image_bytes[:expected_size]
        
        # Convertir a numpy array
        nv21_array = np.frombuffer(image_bytes, dtype=np.uint8)
        
        try:
            # Redimensionar considerando el formato NV21
            nv21_image = nv21_array.reshape((int(height * 1.5), width))
            bgr_image = cv2.cvtColor(nv21_image, cv2.COLOR_YUV2BGR_NV21)
        except Exception as e:
            print(f"Error en conversión de imagen: {str(e)}")
            return [0.0, 0.0]
        
        # Rotar si es necesario
        if rotation == 90:
            bgr_image = cv2.rotate(bgr_image, cv2.ROTATE_90_CLOCKWISE)
            width, height = height, width
        elif rotation == 180:
            bgr_image = cv2.rotate(bgr_image, cv2.ROTATE_180)
        elif rotation == 270:
            bgr_image = cv2.rotate(bgr_image, cv2.ROTATE_90_COUNTERCLOCKWISE)
            width, height = height, width
        
        # Procesamiento de imagen
        gray = cv2.cvtColor(bgr_image, cv2.COLOR_BGR2GRAY)
        _, threshold = cv2.threshold(gray, 120, 255, cv2.THRESH_BINARY_INV)
        
        contours, _ = cv2.findContours(threshold, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
        
        if contours:
            largest_contour = max(contours, key=cv2.contourArea)
            x, y, w, h = cv2.boundingRect(largest_contour)
            
            real_width = (w * distance_cm) / (width * calibration_factor)
            real_height = (h * distance_cm) / (height * calibration_factor)
            
            return [float(real_width), float(real_height)]
        
        return [0.0, 0.0]
    
    except Exception as e:
        print(f"Error en measure_object: {str(e)}")
        return [0.0, 0.0]
    
def diagnostic_mode(image_bytes, width, height, distance_cm, width_ratio, height_ratio, rotation, row_stride):
    try:
        diagnostic_info = "\n[DIAGNOSTIC MODE v2]\n"
        diagnostic_info += f"Dimensions: {width}x{height} (RowStride: {row_stride})\n"
        diagnostic_info += f"Buffer size: {len(image_bytes)} bytes\n"
        
        # Calcular tamaño esperado considerando RowStride
        expected_size = row_stride * int(height * 1.5)
        diagnostic_info += f"Expected size with stride: {expected_size}\n"
        
        # Verificar si el buffer tiene el tamaño correcto
        if len(image_bytes) < expected_size:
            diagnostic_info += "⚠️ Buffer smaller than expected. Adding padding...\n"
            image_bytes += bytes(expected_size - len(image_bytes))
        
        # Convertir a numpy array
        nv21_array = np.frombuffer(image_bytes[:expected_size], dtype=np.uint8)
        
        # Procesar plano Y (luminancia)
        y_plane = nv21_array[:row_stride * height].reshape((height, row_stride))[:, :width]
        diagnostic_info += f"Y plane shape: {y_plane.shape}\n"
        
        # Procesar planos UV (crominancia)
        uv_plane = nv21_array[row_stride * height:].reshape((height // 2, row_stride))[:, :width]
        diagnostic_info += f"UV plane shape: {uv_plane.shape}\n"
        
        # Reconstruir imagen NV21 sin padding
        nv21_no_padding = np.concatenate([
            y_plane.flatten(),
            uv_plane.flatten()
        ])
        
        try:
            # Intentar reshape correcto
            nv21_image = nv21_no_padding.reshape((height * 3 // 2, width))
            diagnostic_info += "✅ NV21 reshape SUCCESS\n"
            
            # Convertir a BGR
            bgr_image = cv2.cvtColor(nv21_image, cv2.COLOR_YUV2BGR_NV21)
            diagnostic_info += f"BGR image shape: {bgr_image.shape}\n"
            
            return diagnostic_info
            
        except Exception as e:
            diagnostic_info += f"❌ Final processing failed: {str(e)}\n"
            return diagnostic_info
            
    except Exception as e:
        return f"Diagnostic error: {str(e)}"
    

def process_image(nv21_bytes, width, height, distance_cm, rotation):
    try:
        # 1. Verificar datos de entrada
        print(f"\nProcesando imagen {width}x{height}")
        print(f"Bytes recibidos: {len(nv21_bytes)}")
        print(f"Rotación: {rotation}°")
        print(f"Distancia: {distance_cm} cm")

        # 2. Convertir a numpy array
        nv21_array = np.frombuffer(nv21_bytes, dtype=np.uint8)
        
        # 3. Redimensionar correctamente para NV21
        nv21_image = nv21_array.reshape((int(height * 1.5), width))
        
        # 4. Convertir a BGR
        bgr_image = cv2.cvtColor(nv21_image, cv2.COLOR_YUV2BGR_NV21)
        print(f"Imagen convertida a BGR: {bgr_image.shape}")

        # 5. Rotar si es necesario
        if rotation == 90:
            bgr_image = cv2.rotate(bgr_image, cv2.ROTATE_90_CLOCKWISE)
            width, height = height, width
        elif rotation == 180:
            bgr_image = cv2.rotate(bgr_image, cv2.ROTATE_180)
        elif rotation == 270:
            bgr_image = cv2.rotate(bgr_image, cv2.ROTATE_90_COUNTERCLOCKWISE)
            width, height = height, width

        return f"Procesado exitoso. Dimensión final: {width}x{height}"

    except Exception as e:
        return f"Error en Python: {str(e)}"











    






















#def test_opencv():
    # Crear una imagen negra de 100x100 píxeles
#    img = np.zeros((100, 100, 3), dtype=np.uint8)
    
    # Dibujar un círculo blanco en el centro de la imagen
#    cv2.circle(img, (50, 50), 25, (255, 255, 255), -1)
    
#    return "OpenCV está funcionando correctamente"

#def test_opencv_with_image():
    # Crear una imagen negra de 100x100 píxeles
#    img = np.zeros((100, 100, 3), dtype=np.uint8)
    
    # Dibujar un círculo blanco en el centro de la imagen
#    cv2.circle(img, (50, 50), 25, (255, 255, 255), -1)
    
    # Guardar la imagen en un directorio accesible
#    file_path = os.path.join(os.path.expanduser("~"), "circle_image.jpg")
#    cv2.imwrite(file_path, img)
    
#    return file_path