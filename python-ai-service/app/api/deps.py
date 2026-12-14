import hmac

from fastapi import Depends, Header

from app.core.config import Settings, get_settings


class UnauthorizedError(Exception):
    pass


def verify_internal_token(
    x_internal_token: str | None = Header(default=None),
    settings: Settings = Depends(get_settings),
) -> None:
    """Only the Spring backend knows the shared secret. Constant-time comparison."""
    if not x_internal_token or not hmac.compare_digest(x_internal_token.encode(), settings.ai_internal_token.encode()):
        raise UnauthorizedError()
