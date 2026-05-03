from storage.membership_store import MembershipStore

store = MembershipStore()

def get_membership_status(email: str):
    return store.get_status(email)

def set_premium(email: str):
    return store.set_premium(email)

def remove_premium(email: str):
    return store.remove_premium(email)
