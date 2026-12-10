# House Price Prediction (Android)

Android Jetpack Compose rewrite of the **California House Price Prediction** project (1990 California Census, ML Course Project 3).

## Features
- **Predict**: Interactive census block sliders (median income, house age, average rooms/bedrooms, population, household size, latitude, longitude) with on-device inference using the trained **Hist Gradient Boosting Regressor**, **Hist Gradient Boosting Classifier** (`Expensive` vs `Not expensive`), and **K-Means** market segment pipeline, plus a California block location map.
- **Model Comparison**: Cross-validation and test evaluation tables across 8 regression models and 5 classifiers, hyperparameter tuning summary, error by price band, confusion matrix, and notebook figures.
- **Market Segments**: K-Means (`k = 5`) silhouette and elbow charts, segment profile table, overlap notice, and PCA/map figures.
- **Limitations**: Key dataset and methodological limitations (1990 census data, $500,000 target cap, block averages, missing features, fairness, and cluster overlap).
