import random
import string
from storage.influencer_store import InfluencerStore

store = InfluencerStore()

def _generate_code(length: int = 8):
    return "".join(random.choices(string.ascii_uppercase + string.digits, k=length))

def list_influencers():
    return store.list_influencers()

def get_influencer(code: str):
    return store.get_influencer(code)

def create_influencer(name: str, code: str | None):
    if code:
        code = code.upper()
    else:
        code = _generate_unique_code()
    influencer = store.create_influencer(name, code)
    if influencer is None:
        return None
    return influencer

def _generate_unique_code():
    while True:
        code = _generate_code()
        if not store.get_influencer(code):
            return code

def delete_influencer(code: str):
    return store.delete_influencer(code)

def register_referral(code: str, email: str):
    return store.register_referral(code, email)

def validate_code(code: str):
    influencer = store.get_influencer(code)
    return influencer is not None
