"""Streamlit app - California House Price Prediction (ML course, Project 3).

The app does NOT train anything. It loads the files saved by the notebook:
    models/best_regressor.joblib, classifier.joblib, kmeans_pipeline.joblib, metrics.json
Every saved model is a full Pipeline, so we only pass the 8 raw values.

Run:  streamlit run app.py
"""
import json
from pathlib import Path

import joblib
import pandas as pd
import streamlit as st

from features import HousingPrep, RAW_COLS  # noqa: F401  (needed to load the joblib files)

ROOT = Path(__file__).resolve().parent
MODEL_DIR = ROOT / "models"
FIG_DIR = ROOT / "reports" / "figures"
USD = 100_000  # the target unit is $100,000

st.set_page_config(page_title="House Price Prediction", page_icon="🏠", layout="wide")


@st.cache_resource
def load_artifacts():
    reg = joblib.load(MODEL_DIR / "best_regressor.joblib")
    clf = joblib.load(MODEL_DIR / "classifier.joblib")
    prep, km = joblib.load(MODEL_DIR / "kmeans_pipeline.joblib")
    with open(MODEL_DIR / "metrics.json", encoding="utf-8") as f:
        metrics = json.load(f)
    return reg, clf, prep, km, metrics


try:
    reg, clf, prep, km, metrics = load_artifacts()
except FileNotFoundError as e:
    st.error(f"Missing file: {e.filename}. Run the notebook first so it saves the models/ folder.")
    st.stop()

st.sidebar.title("🏠 House Price Prediction")
page = st.sidebar.radio("Page", ["Predict", "Model comparison", "Market segments", "Limitations"])
st.sidebar.caption("California Housing (1990 census) - ML course, Project 3")


def show_fig(name, title):
    if (FIG_DIR / name).exists():
        with st.expander(title):
            st.image(str(FIG_DIR / name))


# ---------- page 1: predict ----------
if page == "Predict":
    st.title("Predict a block's house value")
    st.write("Enter the characteristics of a census block. The app returns the predicted price, "
             "whether the block is expensive, and its market segment.")

    c1, c2 = st.columns(2)
    with c1:
        med_inc = st.slider("Median income (x $10,000)", 0.5, 15.0, 3.5, 0.1)
        house_age = st.slider("Median house age (years)", 1, 52, 29)
        ave_rooms = st.slider("Average rooms per household", 1.0, 10.0, 5.2, 0.1)
        ave_bedrms = st.slider("Average bedrooms per household", 0.5, 2.0, 1.05, 0.05)
    with c2:
        population = st.slider("Block population", 3, 5700, 1166)
        ave_occup = st.slider("Average household size", 1.0, 6.0, 2.8, 0.1)
        lat = st.slider("Latitude", 32.5, 42.0, 34.26, 0.01)
        lon = st.slider("Longitude", -124.4, -114.3, -118.49, 0.01)

    if st.button("Predict", type="primary"):
        X = pd.DataFrame([[med_inc, house_age, ave_rooms, ave_bedrms, population, ave_occup, lat, lon]],
                         columns=RAW_COLS)
        price = float(reg.predict(X)[0]) * USD
        p_exp = float(clf.predict_proba(X)[0, 1])
        cluster = int(km.predict(prep.transform(X))[0])
        mae = metrics["regression"]["best_metrics"]["MAE_usd"]
        thr = metrics["classification"]["threshold"] * USD

        m1, m2, m3 = st.columns(3)
        m1.metric("Predicted value", f"${price:,.0f}", f"typical error ±${mae:,.0f}", delta_color="off")
        m2.metric("Class", "Expensive" if p_exp >= 0.5 else "Not expensive",
                  f"{p_exp:.0%} probability expensive", delta_color="off")
        m3.metric("Market segment", f"Cluster {cluster}")
        st.caption(f"'Expensive' means above the training median price (${thr:,.0f}).")
        if price >= 450_000:
            st.warning("The dataset caps prices at $500,000, so the model cannot predict above that "
                       "and is less accurate for expensive blocks.")

        row = pd.DataFrame(metrics["clustering"]["profiles"])
        row = row[row["Cluster"] == cluster]
        if not row.empty:
            r = row.iloc[0]
            st.info(f"**Cluster {cluster}** ({int(r['n_blocks']):,} training blocks): "
                    f"average price ${r['mean_price'] * USD:,.0f}, "
                    f"average income ${r['mean_income'] * 10_000:,.0f}, "
                    f"average house age {r['mean_age']:.0f} years.")
        st.map(pd.DataFrame({"lat": [lat], "lon": [lon]}))

# ---------- page 2: model comparison ----------
elif page == "Model comparison":
    st.title("Model comparison")
    st.write("All numbers below were saved by the notebook after real training.")
    ds, sp, rg = metrics["dataset"], metrics["split"], metrics["regression"]
    st.caption(f"{ds['rows']:,} blocks | {sp['n_train']:,} train / {sp['n_test']:,} test | "
               f"{ds['capped_rows']:,} rows at the $500,000 cap")

    st.subheader("Regression")
    cv_df, test_df = pd.DataFrame(rg["cv"]), pd.DataFrame(rg["test"])
    bm = rg["best_metrics"]
    st.write(f"Final model: **{rg['best_model']}** - test R² {bm['R2']:.3f} "
             f"(train R² {bm['train_R2']:.3f}), average error ${bm['MAE_usd']:,.0f}")
    st.bar_chart(cv_df.set_index("Model")["CV RMSE"])
    t1, t2 = st.tabs(["Cross-validation (train)", "Final test scores"])
    t1.dataframe(cv_df.round(4), use_container_width=True, hide_index=True)
    t2.dataframe(test_df.round(4), use_container_width=True, hide_index=True)

    tn = rg["tuning"]
    st.write(f"Tuning: CV RMSE {tn['untuned_cv_rmse']:.4f} → {tn['tuned_cv_rmse']:.4f} "
             f"({'tuned model used' if tn['used_tuned'] else 'tuning did not help, untuned model used'})")
    with st.expander("Best hyperparameters"):
        st.json(tn["best_params"])

    st.write("Error by price band (USD)")
    st.dataframe(pd.DataFrame(rg["error_by_band"]), hide_index=True)
    ce = rg["capped_effect"]
    st.caption(f"R² with all test rows: {ce['all_rows']['R2']:.3f} | "
               f"without the capped rows: {ce['without_capped']['R2']:.3f}")

    st.subheader("Classification (expensive / not expensive)")
    cls = metrics["classification"]
    st.write(f"Best model (chosen by CV F1): **{cls['best_model']}**")
    st.dataframe(pd.DataFrame(cls["results"]).round(4), use_container_width=True, hide_index=True)
    cm = pd.DataFrame(cls["confusion"], index=["Actual: not expensive", "Actual: expensive"],
                      columns=["Pred: not expensive", "Pred: expensive"])
    st.write("Confusion matrix (test set)")
    st.dataframe(cm)

    st.subheader("Figures from the notebook")
    show_fig("06_predicted_vs_actual.png", "Predicted vs actual")
    show_fig("07_feature_importance.png", "Feature importance")
    show_fig("08_classification.png", "Confusion matrix and ROC")

# ---------- page 3: clustering ----------
elif page == "Market segments":
    st.title("Market segments (K-Means)")
    cl = metrics["clustering"]
    st.write(f"Chosen k = **{cl['k']}** by silhouette score ({cl['silhouette']:.3f}). "
             "The price is not an input; it is only used to describe each segment.")
    by_k = pd.DataFrame(cl["by_k"])
    c1, c2 = st.columns(2)
    c1.caption("Silhouette by k (higher is better)")
    c1.line_chart(by_k.set_index("k")["Silhouette"])
    c2.caption("Inertia by k (elbow)")
    c2.line_chart(by_k.set_index("k")["Inertia"])
    st.dataframe(pd.DataFrame(cl["profiles"]).round(2), use_container_width=True, hide_index=True)
    st.warning("A silhouette of about 0.2 means the clusters overlap. The segments are a useful "
               "summary of the market, not sharply separated groups.")
    show_fig("10_clusters_pca.png", "Clusters (PCA)")
    show_fig("11_clusters_map.png", "Segments on the map")

# ---------- page 4: limitations ----------
else:
    st.title("Limitations")
    st.markdown(
        "- The data is from the **1990 census**: this project is about the method, not today's prices.\n"
        "- The target is **capped at $500,000**, so higher prices cannot be predicted.\n"
        "- Each row is a **block average**, not a single house.\n"
        "- Important features are missing: living area, bathrooms, property condition.\n"
        "- **Fairness:** relying on income and location means the same house in a lower-income area "
        "is valued lower.\n"
        "- Clusters overlap (silhouette about 0.2)."
    )
