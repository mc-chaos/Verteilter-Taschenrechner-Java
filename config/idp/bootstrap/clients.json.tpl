[
  {
    "id": "frontend",
    "name": "Calculator Frontend (BFF)",
    "secret": "generate",
    "redirect_uris": [
      "https://localhost:8443/login/oauth2/code/rauthy"
    ],
    "post_logout_redirect_uris": [
      "https://localhost:8443/"
    ],
    "allowed_origins": [
      "https://localhost:8443"
    ],
    "enabled": true,
    "confidential": true,
    "flows_enabled": [
      "authorization_code",
      "refresh_token",
      "urn:ietf:params:oauth:grant-type:token-exchange"
    ],
    "access_token_alg": "RS256",
    "id_token_alg": "RS256",
    "auth_code_lifetime": 300,
    "access_token_lifetime": 3600,
    "scopes": [
      "openid",
      "profile"
    ],
    "default_scopes": [
      "openid",
      "profile"
    ],
    "challenges": [
      "S256"
    ],
    "force_mfa": false
  },
  {
    "id": "backend",
    "name": "Calculator Backend (SOAP resource server)",
    "secret": "generate",
    "enabled": true,
    "confidential": true,
    "flows_enabled": [
      "client_credentials"
    ],
    "access_token_alg": "RS256",
    "id_token_alg": "RS256",
    "auth_code_lifetime": 300,
    "access_token_lifetime": 300,
    "scopes": [
      "operator:invoke"
    ],
    "default_scopes": [
      "operator:invoke"
    ],
    "force_mfa": false,
    "redirect_uris": []
  },
  {
    "id": "operator-service",
    "name": "Calculator Operator Services",
    "secret": "generate",
    "enabled": true,
    "confidential": true,
    "flows_enabled": [
      "client_credentials"
    ],
    "access_token_alg": "RS256",
    "id_token_alg": "RS256",
    "auth_code_lifetime": 300,
    "access_token_lifetime": 300,
    "scopes": [
      "operator:invoke"
    ],
    "default_scopes": [
      "operator:invoke"
    ],
    "force_mfa": false,
    "redirect_uris": []
  },
  {
    "id": "cleanup-job",
    "name": "Calculator Cleanup Job",
    "secret": "generate",
    "enabled": true,
    "confidential": true,
    "flows_enabled": [
      "client_credentials"
    ],
    "access_token_alg": "RS256",
    "id_token_alg": "RS256",
    "auth_code_lifetime": 300,
    "access_token_lifetime": 300,
    "scopes": [],
    "default_scopes": [],
    "force_mfa": false,
    "redirect_uris": []
  }
]
