from fastapi import APIRouter, Request
from services.membership_service import set_premium
from services.influencer_service import register_referral as influencer_referral, validate_code
from services.referral_service import register_referral as user_referral, calculate_earnings

router = APIRouter()

@router.post("/payment-webhook")
async def payment_webhook(request: Request):
    data = await request.json()
    email = data.get("email")
    code = data.get("code")
    referrer = data.get("referrer")
    revenue = data.get("revenue")

    if not email:
        return {"success": False, "error": "email missing"}

    premium = set_premium(email)

    if code and validate_code(code):
        influencer_referral(code, email)

    if referrer:
        user_referral(referrer, email)
        if revenue is not None:
            calculate_earnings(referrer, revenue)

    return {"success": True, "data": premium}
