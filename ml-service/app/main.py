from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
import logging
import os

from app.schemas.schemas import ScoringRequest, ScoringResponse
from app.models.scorer import HybridLoanScorer

logging.basicConfig(level=os.environ.get("LOG_LEVEL", "INFO"))
logger = logging.getLogger(__name__)

app = FastAPI(
    title="Loan Risk Scoring Engine - ML Service",
    description="Hybrid Logistic Regression + Rule-Based risk scoring microservice",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

scorer = HybridLoanScorer()


@app.get("/health")
async def health():
    return {
        "status": "healthy",
        "model_loaded": scorer.model is not None,
        "model_version": scorer.model_version,
    }


@app.get("/model-info")
async def model_info():
    return {
        "version": scorer.model_version,
        "features": scorer.feature_names,
        "model_loaded": scorer.model is not None,
    }


@app.post("/score", response_model=ScoringResponse)
async def score_application(request: ScoringRequest):
    try:
        logger.info(f"Scoring application: {request.application_id}")
        response = scorer.predict(request)
        logger.info(
            f"Scored {request.application_id}: score={response.risk_score} "
            f"band={response.risk_band} recommendation={response.recommendation}"
        )
        return response
    except Exception as e:
        logger.error(f"Scoring error for {request.application_id}: {str(e)}", exc_info=True)
        raise HTTPException(status_code=500, detail=f"Scoring failed: {str(e)}")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run("app.main:app", host="0.0.0.0", port=8000, reload=True)
