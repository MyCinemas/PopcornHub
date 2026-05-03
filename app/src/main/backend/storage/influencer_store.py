import json
import os
from datetime import datetime

class InfluencerStore:
    def __init__(self):
        self.file_path = "influencer_data.json"
        if not os.path.exists(self.file_path):
            with open(self.file_path, "w") as f:
                json.dump({}, f)

    def _load(self):
        with open(self.file_path, "r") as f:
            return json.load(f)

    def _save(self, data):
        with open(self.file_path, "w") as f:
            json.dump(data, f)

    def list_influencers(self):
        data = self._load()
        return list(data.values())

    def get_influencer(self, code: str):
        data = self._load()
        return data.get(code.upper())

    def create_influencer(self, name: str, code: str):
        data = self._load()
        code = code.upper()
        if code in data:
            return None
        data[code] = {
            "code": code,
            "name": name,
            "totalReferrals": 0,
            "referrals": [],
            "createdAt": datetime.utcnow().isoformat()
        }
        self._save(data)
        return data[code]

    def delete_influencer(self, code: str):
        data = self._load()
        code = code.upper()
        if code not in data:
            return False
        del data[code]
        self._save(data)
        return True

    def register_referral(self, code: str, email: str):
        data = self._load()
        code = code.upper()
        if code not in data:
            return None
        influencer = data[code]
        if email not in influencer["referrals"]:
            influencer["referrals"].append(email)
            influencer["totalReferrals"] = len(influencer["referrals"])
            influencer["lastReferralAt"] = datetime.utcnow().isoformat()
            data[code] = influencer
            self._save(data)
        return influencer
