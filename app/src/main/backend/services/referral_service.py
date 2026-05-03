from storage.referral_store import ReferralStore
from datetime import datetime, timedelta

store = ReferralStore()

def _get_tier_info(total_referrals: int):
    """Returns tier info based on total referrals"""
    if total_referrals <= 250:
        return {
            "tier": 1,
            "reward_per_referral": 5.0,  # £5
            "name": "Tier 1",
            "next_threshold": 250
        }
    elif total_referrals <= 1000:
        return {
            "tier": 2,
            "reward_per_referral": 7.5,  # £7.50
            "name": "Tier 2",
            "next_threshold": 1000
        }
    else:
        return {
            "tier": 3,
            "reward_per_referral": 10.0,  # £10
            "name": "Tier 3",
            "next_threshold": 2500
        }

def register_referral(referrer: str, referred: str, referrer_is_premium: bool = False):
    """Register a new referral - only creates reward if referrer is premium"""
    user = store.get_user(referrer)
    if not user:
        # Create new user entry
        user = store.create_user(referrer, is_premium=referrer_is_premium)
    
    # Check if already referred
    if referred in user.get("referrals", []):
        return {"success": False, "error": "Already referred"}
    
    # Register the referral
    result = store.register_referral(referrer, referred)
    
    # Only create reward if referrer is premium
    if referrer_is_premium:
        tier_info = _get_tier_info(result["totalReferrals"])
        reward_amount = tier_info["reward_per_referral"]
        available_at = datetime.now() + timedelta(hours=24)
        
        store.add_pending_reward(
            referrer, 
            referred, 
            reward_amount, 
            available_at.isoformat()
        )
    
    return {
        "success": True,
        "referrer": referrer,
        "referred": referred,
        "total_referrals": result["totalReferrals"],
        "reward_created": referrer_is_premium
    }

def get_earnings(email: str):
    """Get pending and available rewards for a user"""
    user = store.get_user(email)
    if not user:
        return None
    
    # Process pending rewards that are now available
    store.process_pending_rewards(email)
    
    # Get updated user data
    user = store.get_user(email)
    
    return {
        "pending_rewards": user.get("pending_rewards", []),
        "available_rewards": user.get("available_rewards", []),
        "total_earnings": user.get("total_earnings", 0.0),
        "total_paid": user.get("total_paid", 0.0)
    }

def get_referral_stats(email: str):
    """Get comprehensive referral stats for a user"""
    user = store.get_user(email)
    if not user:
        return None
    
    tier_info = _get_tier_info(user["totalReferrals"])
    
    return {
        "total_referrals": user["totalReferrals"],
        "tier": tier_info,
        "is_premium": user.get("is_premium", False),
        "pending_rewards_count": len(user.get("pending_rewards", [])),
        "available_rewards_count": len(user.get("available_rewards", [])),
        "total_earnings": user.get("total_earnings", 0.0)
    }

def mark_rewards_paid(email: str, reward_ids: list):
    """Mark rewards as paid (for admin payout)"""
    return store.mark_rewards_paid(email, reward_ids)

def leaderboard():
    """Get top referrers"""
    users = store.list_all()
    return sorted(users, key=lambda x: x["totalReferrals"], reverse=True)[:10]
