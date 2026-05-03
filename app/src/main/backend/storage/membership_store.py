import json
import os
from datetime import datetime, timedelta

class MembershipStore:
    def __init__(self):
        self.file_path = "membership_data.json"
        if not os.path.exists(self.file_path):
            with open(self.file_path, "w") as f:
                json.dump({}, f)

    def _load(self):
        with open(self.file_path, "r") as f:
            return json.load(f)

    def _save(self, data):
        with open(self.file_path, "w") as f:
            json.dump(data, f)

    def get_status(self, email: str):
        data = self._load()
        if email not in data:
            return {
                "email": email,
                "isPremium": False,
                "premiumUntil": None
            }
        return data[email]

    def set_premium(self, email: str):
        data = self._load()
        premium_until = (datetime.utcnow() + timedelta(days=30)).isoformat()
        data[email] = {
            "email": email,
            "isPremium": True,
            "premiumUntil": premium_until
        }
        self._save(data)
        return data[email]

    def remove_premium(self, email: str):
        data = self._load()
        data[email] = {
            "email": email,
            "isPremium": False,
            "premiumUntil": None
        }
        self._save(data)
        return data[email]
