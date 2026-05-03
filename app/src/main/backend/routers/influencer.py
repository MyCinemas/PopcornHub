from fastapi import APIRouter
from services.influencer_service import (
    list_influencers,
    get_influencer,
    create_influencer,
    delete_influencer,
    register_referral,
    validate_code,
)

router = APIRouter()

@router.get("/influencer/list")
async def list_influencers_route():
    return list_influencers()

@router.get("/influencer/{code}")
async def get_influencer_route(code: str):
    influencer = get_influencer(code)
    if not influencer:
        return {"found": False}
    return {"found": True, "influencer": influencer}

@router.post("/influencer/create")
async def create_influencer_route(data: dict):
    name = data.get("name")
    code = data.get("code")
    if not name:
        return {"success": False, "error": "name missing"}
    influencer = create_influencer(name, code)
    if influencer is None:
        return {"success": False, "error": "code already exists"}
    return {"success": True, "influencer": influencer}

@router.delete("/influencer/{code}")
async def delete_influencer_route(code: str):
    ok = delete_influencer(code)
    return {"success": ok}

@router.post("/influencer/register-referral")
async def register_referral_route(data: dict):
    code = data.get("code")
    email = data.get("email")
    if not code or not email:
        return {"success": False, "error": "code or email missing"}
    influencer = register_referral(code, email)
    if influencer is None:
        return {"success": False, "error": "invalid code"}
    return {"success": True, "influencer": influencer}

@router.get("/influencer/validate/{code}")
async def validate_code_route(code: str):
    valid = validate_code(code)
    return {"valid": valid}
