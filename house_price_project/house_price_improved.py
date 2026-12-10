# %% [markdown]
# # House Price Prediction - California Housing
# Machine Learning course, Project 3: regression, classification and clustering.
#
# **Run All.** Every number comes from real training on the real data (SEED = 42).
# The first run downloads the dataset once (internet needed); afterwards it works offline.

# %%
import json, sys, warnings
from pathlib import Path
import numpy as np, pandas as pd
import matplotlib.pyplot as plt, seaborn as sns, joblib
from sklearn.datasets import fetch_california_housing
from sklearn.model_selection import train_test_split, cross_validate, KFold, StratifiedKFold, RandomizedSearchCV
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.dummy import DummyRegressor
from sklearn.linear_model import LinearRegression, Ridge, LogisticRegression
from sklearn.tree import DecisionTreeRegressor, DecisionTreeClassifier
from sklearn.ensemble import (RandomForestRegressor, RandomForestClassifier,
                              HistGradientBoostingRegressor, HistGradientBoostingClassifier)
from sklearn.neighbors import KNeighborsRegressor, KNeighborsClassifier
from sklearn.cluster import KMeans
from sklearn.decomposition import PCA
from sklearn.inspection import permutation_importance
from sklearn.metrics import (mean_absolute_error, mean_squared_error, r2_score, accuracy_score,
                             precision_score, recall_score, f1_score, roc_auc_score, roc_curve,
                             confusion_matrix, ConfusionMatrixDisplay, silhouette_score)

warnings.filterwarnings("ignore")
sns.set_theme(style="whitegrid")
SEED = 42

# Everything lives in this one folder
try:
    CWD = Path(__file__).resolve().parent
except NameError:
    CWD = Path.cwd()
ROOT = CWD
DATA, FIG, MODELS = ROOT / "data", ROOT / "reports" / "figures", ROOT / "models"
for p in (DATA, FIG, MODELS):
    p.mkdir(parents=True, exist_ok=True)
sys.path.insert(0, str(ROOT))

# Shared preprocessing (the Streamlit app imports the same file)
from features import HousingPrep, OUTLIER_COLS

# %% [markdown]
# ## 1. Load the data
# Reads the saved CSV if it exists; otherwise downloads from scikit-learn once and saves it,
# so the whole team works on the same file.

# %%
csv = DATA / "california_housing.csv"
if csv.exists():
    df = pd.read_csv(csv)
else:
    df = fetch_california_housing(as_frame=True).frame
    df.to_csv(csv, index=False)
print(df.shape, "| missing:", int(df.isna().sum().sum()), "| duplicates:", int(df.duplicated().sum()))
capped_mask = df["MedHouseVal"] >= 5.0
print(f"Rows at the price cap: {capped_mask.sum()} ({capped_mask.mean():.1%})")
df.describe().T.round(2)

# %% [markdown]
# ## 2. Exploratory data analysis
# Price is capped at 5.00001; income is the strongest single correlate; location matters on the map;
# some averages are extreme outliers.

# %%
fig, ax = plt.subplots(1, 2, figsize=(12, 4))
ax[0].hist(df["MedHouseVal"], bins=50, color="#2f6f9f"); ax[0].set_title("Distribution of MedHouseVal (target)")
ax[1].hist(np.log1p(df["MedHouseVal"]), bins=50, color="#7a4f9e"); ax[1].set_title("log1p(MedHouseVal)")
plt.tight_layout(); plt.savefig(FIG / "01_target_distribution.png", dpi=150); plt.show()

corr = df.corr(numeric_only=True)
plt.figure(figsize=(9, 7)); sns.heatmap(corr, annot=True, fmt=".2f", cmap="RdBu_r", center=0, linewidths=.4)
plt.title("Correlation matrix"); plt.tight_layout(); plt.savefig(FIG / "02_correlation_heatmap.png", dpi=150); plt.show()
print(corr["MedHouseVal"].drop("MedHouseVal").sort_values(ascending=False).round(3))

plt.figure(figsize=(8, 7))
sc = plt.scatter(df["Longitude"], df["Latitude"], c=df["MedHouseVal"], cmap="viridis", s=6, alpha=.6)
plt.colorbar(sc, label="MedHouseVal (x $100,000)"); plt.xlabel("Longitude"); plt.ylabel("Latitude")
plt.title("House values across California"); plt.tight_layout(); plt.savefig(FIG / "03_price_map.png", dpi=150); plt.show()

fig, ax = plt.subplots(1, 4, figsize=(15, 4))
for a, c in zip(ax, OUTLIER_COLS):
    sns.boxplot(y=df[c], ax=a, color="#8fb8d8"); a.set_title(c); a.set_ylabel("")
plt.suptitle("Outliers in raw features (before capping)", y=1.02); plt.tight_layout()
plt.savefig(FIG / "04_outliers_boxplots.png", dpi=150, bbox_inches="tight"); plt.show()

# %% [markdown]
# ## 3. Preprocessing
# `HousingPrep` (in `src/features.py`) clips outliers at the 1st/99th percentile and adds 4 features.
# `make_pipe` chains it with `StandardScaler` and a model, so cross-validation re-learns the limits and
# the scaling on each training fold only (no leakage). Split: 80/20, stratified by income quintile.

# %%
def make_pipe(model):
    return Pipeline([("prep", HousingPrep()), ("scale", StandardScaler()), ("model", model)])


X, y = df.drop(columns="MedHouseVal"), df["MedHouseVal"]
income_bins = pd.qcut(X["MedInc"], 5, labels=False)
X_tr, X_te, y_tr, y_te = train_test_split(X, y, test_size=.2, random_state=SEED, stratify=income_bins)
print("Train:", X_tr.shape, "Test:", X_te.shape)

# %% [markdown]
# ## 4. Regression: compare 7 models (5-fold CV on the training set, RMSE)

# %%
regs = {
    "Baseline (mean)": DummyRegressor(),
    "Linear Regression": LinearRegression(),
    "Ridge": Ridge(alpha=1.0, random_state=SEED),
    "Decision Tree": DecisionTreeRegressor(max_depth=10, random_state=SEED),
    "Random Forest": RandomForestRegressor(n_estimators=100, max_features=.6, random_state=SEED, n_jobs=-1),
    "Hist Gradient Boosting": HistGradientBoostingRegressor(max_iter=300, learning_rate=.08, random_state=SEED),
    "KNN (k=8)": KNeighborsRegressor(n_neighbors=8, weights="distance"),
}
cv = KFold(5, shuffle=True, random_state=SEED)
rows = []
for name, m in regs.items():
    r = cross_validate(make_pipe(m), X_tr, y_tr, cv=cv, scoring="neg_root_mean_squared_error", n_jobs=-1)
    rows.append({"Model": name, "CV RMSE": -r["test_score"].mean(), "CV std": r["test_score"].std()})
cv_df = pd.DataFrame(rows).sort_values("CV RMSE").reset_index(drop=True)
print(cv_df.round(4))

order = cv_df.sort_values("CV RMSE", ascending=False)
colors = ["#b0b0b0" if m.startswith("Baseline") else ("#c0392b" if m == cv_df.loc[0, "Model"] else "#2f6f9f")
          for m in order["Model"]]
plt.figure(figsize=(9, 4.5)); plt.barh(order["Model"], order["CV RMSE"], color=colors)
plt.xlabel("CV RMSE (lower is better)"); plt.title("Model comparison - 5-fold cross-validation")
plt.tight_layout(); plt.savefig(FIG / "05_model_comparison_cv.png", dpi=150); plt.show()

# %% [markdown]
# ## 5. Hyperparameter tuning (Hist Gradient Boosting)
# RandomizedSearchCV on the whole Pipeline, so the tuning is leakage-free.

# %%
N_ITER = 20
search = RandomizedSearchCV(
    make_pipe(HistGradientBoostingRegressor(random_state=SEED)),
    {"model__max_iter": [200, 400, 600], "model__learning_rate": [.03, .05, .08],
     "model__max_depth": [None, 6, 10], "model__min_samples_leaf": [20, 40, 80],
     "model__l2_regularization": [0, .1, 1.0]},
    n_iter=N_ITER, cv=cv, scoring="neg_root_mean_squared_error", random_state=SEED, n_jobs=-1)
search.fit(X_tr, y_tr)
untuned_cv = float(cv_df.loc[cv_df.Model == "Hist Gradient Boosting", "CV RMSE"].iloc[0])
tuned_cv = float(-search.best_score_)
print("Best params:", search.best_params_)
print(f"Tuned CV RMSE: {tuned_cv:.4f} (untuned: {untuned_cv:.4f})")

# Keep the tuned model only if it really improved the CV score
use_tuned = tuned_cv <= untuned_cv
if use_tuned:
    best_reg, best_reg_name = search.best_estimator_, "HGB (tuned)"
    cv_df = pd.concat([cv_df, pd.DataFrame([{"Model": "HGB (tuned)", "CV RMSE": tuned_cv, "CV std": np.nan}])],
                      ignore_index=True).sort_values("CV RMSE").reset_index(drop=True)
else:
    best_reg = make_pipe(regs["Hist Gradient Boosting"]).fit(X_tr, y_tr)
    best_reg_name = "Hist Gradient Boosting"
print("Final regressor:", best_reg_name)

# %% [markdown]
# ## 6. Final test evaluation and overfitting check
# Each model is fitted on the full training set and scored once on the untouched test set.

# %%
def scores(model, Xa, ya):
    p = model.predict(Xa)
    return {"MAE": mean_absolute_error(ya, p), "RMSE": mean_squared_error(ya, p) ** .5, "R2": r2_score(ya, p)}


test_rows = []
for name, m in regs.items():
    test_rows.append({"Model": name, **scores(make_pipe(m).fit(X_tr, y_tr), X_te, y_te)})
if use_tuned:
    test_rows.append({"Model": "HGB (tuned)", **scores(best_reg, X_te, y_te)})
test_df = pd.DataFrame(test_rows).sort_values("RMSE").reset_index(drop=True)
test_df["MAE (USD)"] = test_df["MAE"] * 1e5
print(test_df.round(4))

tr_s, te_s = scores(best_reg, X_tr, y_tr), scores(best_reg, X_te, y_te)
print(f"Train R2 {tr_s['R2']:.3f} vs Test R2 {te_s['R2']:.3f} (a large gap would mean overfitting)")

# %% [markdown]
# ## 7. Error analysis
# Effect of the $500,000 cap, error by price band, predicted vs actual, residuals.

# %%
pred = best_reg.predict(X_te)
mask = (y_te < 5.0).values
all_rows = {"RMSE": mean_squared_error(y_te, pred) ** .5, "R2": r2_score(y_te, pred)}
no_cap = {"RMSE": mean_squared_error(y_te[mask], pred[mask]) ** .5, "R2": r2_score(y_te[mask], pred[mask])}
print(f"All test rows      : RMSE {all_rows['RMSE']:.4f}, R2 {all_rows['R2']:.4f}")
print(f"Without capped rows: RMSE {no_cap['RMSE']:.4f}, R2 {no_cap['R2']:.4f}")

bands = pd.cut(y_te, [0, 1, 2, 3, 4, 5.1], labels=["<$100k", "100-200k", "200-300k", "300-400k", "400k+"])
err = pd.DataFrame({"band": bands.astype(str).values, "abs_err": np.abs(y_te.values - pred) * 1e5})
band_df = err.groupby("band", sort=False).abs_err.agg(["count", "mean"]).round(0).reset_index()
band_df.columns = ["band", "count", "mean_abs_err_usd"]
print(band_df)

fig, ax = plt.subplots(1, 2, figsize=(12, 4.5))
ax[0].scatter(y_te, pred, s=8, alpha=.35, color="#2f6f9f"); ax[0].plot([0, 5], [0, 5], "r--", label="Perfect prediction")
ax[0].set_xlabel("Actual MedHouseVal"); ax[0].set_ylabel("Predicted MedHouseVal")
ax[0].set_title(f"Predicted vs Actual - {best_reg_name}"); ax[0].legend()
resid = y_te.values - pred
ax[1].hist(resid, bins=60, color="#7a4f9e"); ax[1].axvline(0, color="r", ls="--"); ax[1].set_title("Residuals (actual - predicted)")
plt.tight_layout(); plt.savefig(FIG / "06_predicted_vs_actual.png", dpi=150); plt.show()
print(f"Residual mean {resid.mean():.4f} | std {resid.std():.4f}")

# %% [markdown]
# ## 8. Feature importance (two methods)
# Random Forest importance (inside the trees) vs permutation importance (shuffle on the test set).

# %%
names = list(HousingPrep().fit(X_tr).transform(X_tr.head()).columns)
Xt_te = Pipeline(best_reg.steps[:-1]).transform(X_te)
perm = permutation_importance(best_reg.named_steps["model"], Xt_te, y_te, n_repeats=5, random_state=SEED,
                              n_jobs=-1, scoring="neg_root_mean_squared_error")
perm_s = pd.Series(perm.importances_mean, index=names).sort_values()
rf = make_pipe(RandomForestRegressor(n_estimators=100, max_features=.6, random_state=SEED, n_jobs=-1)).fit(X_tr, y_tr)
rf_s = pd.Series(rf.named_steps["model"].feature_importances_, index=names).sort_values()

fig, ax = plt.subplots(1, 2, figsize=(13, 5))
rf_s.plot.barh(ax=ax[0], color="#2f6f9f"); ax[0].set_title("Random Forest feature importance")
perm_s.plot.barh(ax=ax[1], color="#c0392b"); ax[1].set_title(f"Permutation importance - {best_reg_name}")
plt.tight_layout(); plt.savefig(FIG / "07_feature_importance.png", dpi=150); plt.show()
print(perm_s.sort_values(ascending=False).round(4))

# %% [markdown]
# ## 9. Classification: expensive or not?
# Label = 1 when the price is above the training median (balanced classes). The model is chosen by
# cross-validated F1 on the training set; the test set is used once for the final report.

# %%
thr = float(y_tr.median())
yc_tr, yc_te = (y_tr > thr).astype(int), (y_te > thr).astype(int)
print(f"Threshold {thr:.3f} (= ${thr * 1e5:,.0f}) | train classes:", yc_tr.value_counts().to_dict())

clfs = {
    "Logistic Regression": LogisticRegression(max_iter=2000, random_state=SEED),
    "KNN (k=15)": KNeighborsClassifier(n_neighbors=15, weights="distance"),
    "Decision Tree": DecisionTreeClassifier(max_depth=8, random_state=SEED),
    "Random Forest": RandomForestClassifier(n_estimators=100, max_features=.6, random_state=SEED, n_jobs=-1),
    "Hist Gradient Boosting": HistGradientBoostingClassifier(max_iter=200, learning_rate=.08, random_state=SEED),
}
skf = StratifiedKFold(5, shuffle=True, random_state=SEED)
crow, trow, cls_fit, cls_proba = [], [], {}, {}
for name, c in clfs.items():
    r = cross_validate(make_pipe(c), X_tr, yc_tr, cv=skf, scoring="f1", n_jobs=-1)
    crow.append({"Model": name, "CV F1": r["test_score"].mean()})
    pipe = make_pipe(c).fit(X_tr, yc_tr)
    pc, pp = pipe.predict(X_te), pipe.predict_proba(X_te)[:, 1]
    cls_fit[name], cls_proba[name] = pipe, pp
    trow.append({"Model": name, "Accuracy": accuracy_score(yc_te, pc), "Precision": precision_score(yc_te, pc),
                 "Recall": recall_score(yc_te, pc), "F1": f1_score(yc_te, pc), "ROC-AUC": roc_auc_score(yc_te, pp)})
ccv = pd.DataFrame(crow).sort_values("CV F1", ascending=False).reset_index(drop=True)
cls_df = pd.DataFrame(trow).sort_values("F1", ascending=False).reset_index(drop=True)
best_clf_name = ccv.loc[0, "Model"]          # chosen on training data only
best_clf = cls_fit[best_clf_name]
print(ccv.round(4)); print(cls_df.round(4))

cm = confusion_matrix(yc_te, best_clf.predict(X_te))
print(best_clf_name, "\n", cm)
fig, ax = plt.subplots(1, 2, figsize=(12, 4.5))
ConfusionMatrixDisplay.from_predictions(yc_te, best_clf.predict(X_te), display_labels=["Not expensive", "Expensive"],
                                        cmap="Blues", ax=ax[0], colorbar=False)
ax[0].set_title(f"Confusion matrix - {best_clf_name}")
for name, proba in cls_proba.items():
    fpr, tpr, _ = roc_curve(yc_te, proba)
    ax[1].plot(fpr, tpr, lw=1.6, label=f"{name} (AUC={roc_auc_score(yc_te, proba):.3f})")
ax[1].plot([0, 1], [0, 1], "k--", lw=1); ax[1].set_xlabel("False Positive Rate"); ax[1].set_ylabel("True Positive Rate")
ax[1].set_title("ROC curves - all classifiers"); ax[1].legend(fontsize=8)
plt.tight_layout(); plt.savefig(FIG / "08_classification.png", dpi=150); plt.show()

# %% [markdown]
# ## 10. Clustering: market segments
# K-Means on the preprocessed features (the price is NOT an input). k is chosen by silhouette score.
# A low silhouette (about 0.2) means the clusters overlap: say so in the discussion.

# %%
prep = Pipeline([("prep", HousingPrep()), ("scale", StandardScaler())]).fit(X_tr)
Z = prep.transform(X_tr)
sil = []
for k in range(2, 9):
    km = KMeans(k, random_state=SEED, n_init=10).fit(Z)
    sil.append({"k": k, "Inertia": km.inertia_,
                "Silhouette": silhouette_score(Z, km.labels_, sample_size=min(5000, len(Z)), random_state=SEED)})
sil = pd.DataFrame(sil); print(sil.round(3))
K = int(sil.loc[sil.Silhouette.idxmax(), "k"])
kmeans = KMeans(K, random_state=SEED, n_init=10).fit(Z)

prof = (prep.named_steps["prep"].transform(X_tr).assign(Cluster=kmeans.labels_, Price=y_tr.values)
        .groupby("Cluster").agg(n_blocks=("Price", "size"), mean_price=("Price", "mean"),
                                mean_income=("MedInc", "mean"), mean_age=("HouseAge", "mean"),
                                mean_rooms=("AveRooms", "mean"))
        .sort_values("mean_price", ascending=False).round(3).reset_index())
print(prof)
print(f"k={K}, silhouette={sil.Silhouette.max():.3f}")

fig, ax = plt.subplots(1, 2, figsize=(12, 4))
ax[0].plot(sil["k"], sil["Inertia"], "o-", color="#2f6f9f"); ax[0].set_title("Elbow method (Inertia)"); ax[0].set_xlabel("k")
ax[1].plot(sil["k"], sil["Silhouette"], "o-", color="#c0392b"); ax[1].set_title("Silhouette score by k"); ax[1].set_xlabel("k")
plt.tight_layout(); plt.savefig(FIG / "09_clustering_selection.png", dpi=150); plt.show()

pca = PCA(n_components=2, random_state=SEED); coords = pca.fit_transform(Z)
plt.figure(figsize=(8, 6)); sc = plt.scatter(coords[:, 0], coords[:, 1], c=kmeans.labels_, cmap="tab10", s=6, alpha=.6)
plt.colorbar(sc, label="Cluster"); plt.title(f"K-Means clusters (k={K}) projected with PCA")
plt.xlabel(f"PC1 ({pca.explained_variance_ratio_[0]:.1%} of variance)")
plt.ylabel(f"PC2 ({pca.explained_variance_ratio_[1]:.1%} of variance)")
plt.tight_layout(); plt.savefig(FIG / "10_clusters_pca.png", dpi=150); plt.show()

plt.figure(figsize=(8, 7)); sc = plt.scatter(X_tr["Longitude"], X_tr["Latitude"], c=kmeans.labels_, cmap="tab10", s=6, alpha=.7)
plt.colorbar(sc, label="Cluster"); plt.xlabel("Longitude"); plt.ylabel("Latitude"); plt.title("Market segments on the map")
plt.tight_layout(); plt.savefig(FIG / "11_clusters_map.png", dpi=150); plt.show()

# %% [markdown]
# ## 11. Save everything for the Streamlit app
# Each saved model is a full Pipeline: the app passes the 8 raw values and gets a prediction.

# %%
joblib.dump(best_reg, MODELS / "best_regressor.joblib")
joblib.dump(best_clf, MODELS / "classifier.joblib")
joblib.dump((prep, kmeans), MODELS / "kmeans_pipeline.joblib")

metrics = {
    "dataset": {"rows": int(df.shape[0]), "features": int(X.shape[1]), "capped_rows": int(capped_mask.sum())},
    "split": {"n_train": int(len(X_tr)), "n_test": int(len(X_te))},
    "regression": {
        "best_model": best_reg_name,
        "cv": cv_df.to_dict("records"),
        "test": test_df.to_dict("records"),
        "tuning": {"best_params": {k: (v if v is None else float(v)) for k, v in search.best_params_.items()},
                   "tuned_cv_rmse": tuned_cv, "untuned_cv_rmse": untuned_cv, "used_tuned": bool(use_tuned)},
        "best_metrics": {**te_s, "MAE_usd": te_s["MAE"] * 1e5, "train_R2": tr_s["R2"]},
        "capped_effect": {"all_rows": all_rows, "without_capped": no_cap},
        "error_by_band": band_df.to_dict("records"),
        "permutation_importance": perm_s.sort_values(ascending=False).to_dict(),
    },
    "classification": {"threshold": thr, "best_model": best_clf_name, "cv": ccv.to_dict("records"),
                       "results": cls_df.to_dict("records"), "confusion": cm.tolist()},
    "clustering": {"k": K, "silhouette": float(sil.Silhouette.max()), "by_k": sil.to_dict("records"),
                   "profiles": prof.to_dict("records")},
}
with open(MODELS / "metrics.json", "w", encoding="utf-8") as f:
    json.dump(metrics, f, indent=2, default=lambda o: o.item() if hasattr(o, "item") else str(o))
print("saved:", sorted(p.name for p in MODELS.iterdir()))
