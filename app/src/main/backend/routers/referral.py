from fastapi import APIRouter
from services.referral_service import (
    register_referral,
    get_earnings,
    get_referral_stats,
    mark_rewards_paid,
    leaderboard
)

router = APIRouter()

@router.post("/referral/register")
async def register_referral_route(data: dict):
    """Register a new referral"""
    referrer = data.get("referrer")
    referred = data.get("referred")
    referrer_is_premium = data.get("referrer_is_premium", False)
    
    if not referrer or not referred:
        return {"success": False, "error": "missing fields"}
    
    result = register_referral(referrer, referred, referrer_is_premium)
    return result

@router.get("/referral/earnings/{email}")
async def get_earnings_route(email: str):
    """Get pending and available rewards for a user"""
    earnings = get_earnings(email)
    if not earnings:
        return {"success": False, "error": "user not found"}
    return {"success": True, "data": earnings}

@router.get("/referral/stats/{email}")
async def get_stats_route(email: str):
    """Get comprehensive referral stats for a user"""
    stats = get_referral_stats(email)
    if not stats:
        return {"success": False, "error": "user not found"}
    return {"success": True, "data": stats}

@router.post("/referral/mark-paid")
async def mark_paid_route(data: dict):
    """Mark rewards as paid (admin only)"""
    email = data.get("email")
    reward_ids = data.get("reward_ids", [])
    
    if not email or not reward_ids:
        return {"success": False, "error": "missing fields"}
    
    result = mark_rewards_paid(email, reward_ids)
    return {"success": True, "data": result}

@router.get("/referral/leaderboard")
async def leaderboard_route():
    """Get top referrers"""
    return {"success": True, "data": leaderboard()}
