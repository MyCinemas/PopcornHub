import requests

class RevolutService:
    def __init__(self):
        self.placeholder_link = "https://revolut.me/placeholder"

    def get_payment_link(self):
        return {"url": self.placeholder_link}

    def verify_payment(self, data: dict):
        return True
