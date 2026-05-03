from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from routers import membership, payment_webhook, influencer
from routers import referral


app = FastAPI(
    title="PopcornHub Backend",
    version="1.0.0"
)

origins = ["*"]

app.add_middleware(
    CORSMiddleware,
    allow_origins=origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.get("/health")
async def health():
    return {"status": "ok"}

app.include_router(membership.router, prefix="/membership", tags=["membership"])
app.include_router(payment_webhook.router, prefix="/membership", tags=["payment-webhook"])
app.include_router(influencer.router, prefix="/membership", tags=["influencer"])
app.include_router(referral.router, prefix="/membership", tags=["referral"])