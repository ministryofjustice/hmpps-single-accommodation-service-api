#!/bin/bash

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/admin-job-common.sh"

print_usage() {
  echo "Name:"
  echo "  delete-public-protection-checker - delete all public protection checks for a CRN"
  echo ""
  echo "Synopsis:"
  echo "  $0 <dev|test> <CRN>"
  echo ""
  echo "Description:"
  echo "  Deletes all public protection checks linked to the CRN, including archived cases."
  echo "  Does nothing if no matching checks exist. Requires kubectl, jq, curl and SAS admin credentials."
  echo ""
  echo "Examples:"
  echo "  $0 dev A123456"
  echo "  $0 test A123456"
}

if [ $# -ne 2 ]; then
  print_usage
  exit 1
fi

ENVIRONMENT="$1"
CRN="$2"

case "$ENVIRONMENT" in
  dev|test) ;;
  *)
    echo "Error: Environment must be dev or test" >&2
    exit 1
    ;;
esac

if [[ ! "$CRN" =~ ^[A-Z][0-9]{6}$ ]]; then
  echo "Error: CRN must be in format A123456" >&2
  exit 1
fi

ENV_NAME="$(get_service_url_suffix "$ENVIRONMENT")"
AUTH_TOKEN="$(get_admin_auth_token "$ENVIRONMENT")"

echo "Deleting public protection checks for $CRN in $ENVIRONMENT..."

curl --fail --silent --show-error \
  -X DELETE \
  "https://single-accommodation-service-api${ENV_NAME}.hmpps.service.justice.gov.uk/admin/public-protection-checker/$CRN" \
  -H "Authorization: Bearer $AUTH_TOKEN"

echo
echo "Public protection checks deleted (if any existed)"
