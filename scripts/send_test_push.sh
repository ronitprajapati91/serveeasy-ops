#!/usr/bin/env bash
# Sends a test FCM message to one device through the FCM HTTP v1 API.
#
# Usage:
#   scripts/send_test_push.sh <service-account.json> <device-token> <type> <booking-id> [--notification]
#
#   type            new_booking | booking_cancelled
#   --notification  send a notification+data message (system shows it when the app is in
#                   background/killed, channel set via android.notification.channel_id).
#                   Default is a DATA-ONLY message: the app always builds the notification
#                   itself, picks the channel from `type` and refreshes Room.
#
# The service-account key comes from Firebase console -> Project settings -> Service accounts
# -> Generate new private key. Keep it OUTSIDE the repo; never commit it.
#
# Only needs curl, openssl and python3 (all preinstalled on macOS).
set -euo pipefail

if [[ $# -lt 4 ]]; then
  sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'
  exit 1
fi

SA_FILE="$1"
DEVICE_TOKEN="$2"
TYPE="$3"
BOOKING_ID="$4"
MODE="${5:-}"

case "$TYPE" in
  new_booking)
    TITLE="New booking"
    BODY="Booking $BOOKING_ID: a customer just booked a service"
    ;;
  booking_cancelled)
    TITLE="Booking cancelled"
    BODY="Booking $BOOKING_ID was cancelled by the customer"
    ;;
  *)
    echo "type must be new_booking or booking_cancelled" >&2
    exit 1
    ;;
esac

[[ -f "$SA_FILE" ]] || { echo "Service account file not found: $SA_FILE" >&2; exit 1; }

json_field() { python3 -I -c 'import json,sys; print(json.load(open(sys.argv[1]))[sys.argv[2]])' "$SA_FILE" "$1"; }
b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }

PROJECT_ID="$(json_field project_id)"
CLIENT_EMAIL="$(json_field client_email)"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
json_field private_key > "$WORK/key.pem"
chmod 600 "$WORK/key.pem"

# 1. Signed JWT -> OAuth access token (scope: firebase.messaging)
NOW="$(date +%s)"
HEADER="$(printf '{"alg":"RS256","typ":"JWT"}' | b64url)"
CLAIMS="$(printf '{"iss":"%s","scope":"https://www.googleapis.com/auth/firebase.messaging","aud":"https://oauth2.googleapis.com/token","iat":%s,"exp":%s}' \
  "$CLIENT_EMAIL" "$NOW" "$((NOW + 3600))" | b64url)"
SIGNATURE="$(printf '%s.%s' "$HEADER" "$CLAIMS" | openssl dgst -sha256 -sign "$WORK/key.pem" | b64url)"
JWT="$HEADER.$CLAIMS.$SIGNATURE"

TOKEN_RESPONSE="$(curl -sS https://oauth2.googleapis.com/token \
  --data-urlencode 'grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer' \
  --data-urlencode "assertion=$JWT")"
ACCESS_TOKEN="$(printf '%s' "$TOKEN_RESPONSE" | python3 -I -c 'import json,sys; print(json.load(sys.stdin).get("access_token",""))')"
if [[ -z "$ACCESS_TOKEN" ]]; then
  echo "Could not get an access token: $TOKEN_RESPONSE" >&2
  exit 1
fi

# 2. Build the message
MESSAGE="$(python3 -I - "$DEVICE_TOKEN" "$TYPE" "$BOOKING_ID" "$TITLE" "$BODY" "$MODE" <<'PY'
import json, sys
token, typ, booking_id, title, body, mode = sys.argv[1:7]
message = {
    "token": token,
    # Strings only: FCM data values must be strings. The app reads these keys.
    "data": {"type": typ, "booking_id": booking_id, "title": title, "body": body},
    # HIGH priority so a data message wakes a backgrounded / Dozing app.
    "android": {"priority": "HIGH"},
}
if mode == "--notification":
    message["notification"] = {"title": title, "body": body}
    # Without this, the system would use the manifest default channel (new_booking).
    message["android"]["notification"] = {"channel_id": typ}
print(json.dumps({"message": message}))
PY
)"

# 3. Send
echo "Sending ${MODE:---data-only} '$TYPE' for $BOOKING_ID to project $PROJECT_ID ..."
curl -sS -X POST "https://fcm.googleapis.com/v1/projects/$PROJECT_ID/messages:send" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json; charset=utf-8" \
  -d "$MESSAGE"
echo
