from fastapi import APIRouter
from services.membership_service import set_premium, remove_premium, get_membership_status

router = APIRouter()

@router.get("/status/{email}")
async def status(email: str):
    return get_membership_status(email)

@router.post("/set-premium")
async def set_premium_route(data: dict):
    email = data.get("email")
    return set_premium(email)

@router.post("/remove-premium")
async def remove_premium_route(data: dict):
    email = data.get("email")
    return remove_premium(email)

@router.get("/revolut-link")
async def revolut_link():
    return {
        "url": "https://revolut.me/placeholder"
    }
