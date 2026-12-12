"""Shared preprocessing: used by the notebook AND the Streamlit app.

Keep this file unchanged between training and the app, otherwise the saved
models (joblib) will not load or will give different results.
"""
import numpy as np
from sklearn.base import BaseEstimator, TransformerMixin

RAW_COLS = ["MedInc", "HouseAge", "AveRooms", "AveBedrms",
            "Population", "AveOccup", "Latitude", "Longitude"]
OUTLIER_COLS = ["AveRooms", "AveBedrms", "AveOccup", "Population"]
CITIES = {"Los Angeles": (34.05, -118.24), "San Francisco": (37.77, -122.42),
          "San Diego": (32.72, -117.16), "San Jose": (37.34, -121.89),
          "Sacramento": (38.58, -121.49), "Fresno": (36.74, -119.79)}


def km_to_nearest_city(lat, lon):
    """Haversine distance (km) from each block to the closest major city."""
    d = []
    for clat, clon in CITIES.values():
        dlat, dlon = np.radians(lat - clat), np.radians(lon - clon)
        a = (np.sin(dlat / 2) ** 2
             + np.cos(np.radians(clat)) * np.cos(np.radians(lat)) * np.sin(dlon / 2) ** 2)
        d.append(6371 * 2 * np.arcsin(np.sqrt(a)))
    return np.min(d, axis=0)


class HousingPrep(BaseEstimator, TransformerMixin):
    """Cap outliers at the 1st/99th percentile (learned in fit) + add 4 features."""

    def fit(self, X, y=None):
        self.caps_ = {c: (float(X[c].quantile(.01)), float(X[c].quantile(.99)))
                      for c in OUTLIER_COLS}
        return self

    def transform(self, X):
        X = X.copy()
        for c, (lo, hi) in self.caps_.items():
            X[c] = X[c].clip(lo, hi)
        X["RoomsPerPerson"] = X["AveRooms"] / X["AveOccup"]
        X["BedroomRatio"] = X["AveBedrms"] / X["AveRooms"]
        X["Households"] = X["Population"] / X["AveOccup"]
        X["MinCityDist_km"] = km_to_nearest_city(X["Latitude"].values, X["Longitude"].values)
        return X
