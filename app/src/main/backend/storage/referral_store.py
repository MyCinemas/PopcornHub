import json
import os
from datetime import datetime

class ReferralStore:
    def __init__(self):
        self.file_path = "referral_data.json"
        if not os.path.exists(self.file_path):
            with open(self.file_path, "w") as f:
                json.dump({}, f)

    def _load(self):
        with open(self.file_path, "r") as f:
            return json.load(f)

    def _save(self, data):
        with open(self.file_path, "w") as f:
            json.dump(data, f, indent=2)

    def create_user(self, email: str, is_premium: bool = False):
        """Create a new user entry"""
        data = self._load()
        data[email] = {
            "email": email,
            "is_premium": is_premium,
            "referrals": [],
            "totalReferrals": 0,
            "pending_rewards": [],
            "available_rewards": [],
            "total_earnings": 0.0,
            "total_paid": 0.0
        }
        self._save(data)
        return data[email]

    def register_referral(self, referrer: str, referred: str):
        """Register a referral"""
        data = self._load()
        if referrer not in data:
            data[referrer] = self.create_user(referrer)
        
        if referred not in data[referrer]["referrals"]:
            data[referrer]["referrals"].append(referred)
            data[referrer]["totalReferrals"] = len(data[referrer]["referrals"])
            self._save(data)
        return data[referrer]

    def add_pending_reward(self, referrer: str, referred: str, amount: float, available_at: str):
        """Add a pending reward"""
        data = self._load()
        if referrer not in data:
            return None
        
        reward = {
            "id": f"reward_{referrer}_{len(data[referrer]['pending_rewards'])}",
            "referred_user": referred,
            "amount": amount,
            "status": "PENDING",
            "created_at": datetime.now().isoformat(),
            "available_at": available_at
        }
        data[referrer]["pending_rewards"].append(reward)
        self._save(data)
        return reward

    def process_pending_rewards(self, email: str):
        """Move pending rewards to available if 24 hours have passed"""
        data = self._load()
        if email not in data:
            return
        
        now = datetime.now()
        user = data[email]
        
        # Process pending rewards
        still_pending = []
        for reward in user["pending_rewards"]:
            available_at = datetime.fromisoformat(reward["available_at"])
            if now >= available_at:
                # Move to available
                reward["status"] = "AVAILABLE"
                user["available_rewards"].append(reward)
                user["total_earnings"] += reward["amount"]
            else:
                still_pending.append(reward)
        
        user["pending_rewards"] = still_pending
        self._save(data)

    def mark_rewards_paid(self, email: str, reward_ids: list):
        """Mark rewards as paid"""
        data = self._load()
        if email not in data:
            return None
        
        user = data[email]
        total_paid = 0.0
        
        # Mark specified rewards as paid
        new_available = []
        for reward in user["available_rewards"]:
            if reward["id"] in reward_ids:
                reward["status"] = "PAID"
                reward["paid_at"] = datetime.now().isoformat()
                total_paid += reward["amount"]
            else:
                new_available.append(reward)
        
        user["available_rewards"] = new_available
        user["total_paid"] += total_paid
        self._save(data)
        
        return {"paid_count": len(reward_ids), "total_amount": total_paid}

    def get_user(self, email: str):
        data = self._load()
        return data.get(email)

    def list_all(self):
        data = self._load()
        return list(data.values())

    def update_premium_status(self, email: str, is_premium: bool):
        """Update user's premium status"""
        data = self._load()
        if email not in data:
            return None
        data[email]["is_premium"] = is_premium
        self._save(data)
        return data[email]
