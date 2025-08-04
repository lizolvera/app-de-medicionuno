def greet(name):
    return f"Hola {name}, desde Python!"

def calculate_sum(a, b):
    return a + b

def execute_raw(code):
    try:
        # ¡Cuidado! Esto puede ser peligroso con código no confiable
        return str(eval(code))
    except Exception as e:
        return f"Error: {str(e)}"