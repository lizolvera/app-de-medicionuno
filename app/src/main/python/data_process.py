import numpy as np
import pandas as pd

def analyze_data(data_list):
    arr = np.array(data_list)
    return {
        "mean": float(np.mean(arr)),
        "std": float(np.std(arr)),
        "max": float(np.max(arr)),
        "min": float(np.min(arr))
    }