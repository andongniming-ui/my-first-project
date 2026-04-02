#!/bin/bash
# N-LSFT Test Script — PL2 (port 8081) vs VT (port 8082)
# Validates all 10 injected bugs are detectable

PL2="http://localhost:8081"
VT="http://localhost:8082"
PASS=0
FAIL=0

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

pass() { echo -e "  ${GREEN}✅ PASS${NC}: $1"; PASS=$((PASS+1)); }
fail() { echo -e "  ${RED}❌ FAIL${NC}: $1"; FAIL=$((FAIL+1)); }
info() { echo -e "  ${YELLOW}   INFO${NC}: $1"; }

echo "============================================================"
echo "  N-LSFT Bug Detection Test Report"
echo "  PL2 (correct): $PL2  |  VT (buggy): $VT"
echo "============================================================"

# ---- Bug 1: EMI formula ----
echo ""
echo "[Bug1] EMI formula — exponent base: annualRate vs monthlyRate"
PL2_EMI=$(curl -s "$PL2/api/products/1/calculate?amount=80000&termMonths=24" | python3 -c "import json,sys; print(json.load(sys.stdin)['monthlyPayment'])")
VT_EMI=$(curl -s "$VT/api/products/1/calculate?amount=80000&termMonths=24"  | python3 -c "import json,sys; print(json.load(sys.stdin)['monthlyPayment'])")
info "PL2 monthlyPayment=$PL2_EMI  |  VT monthlyPayment=$VT_EMI"
[ "$PL2_EMI" != "$VT_EMI" ] && pass "EMI values differ" || fail "EMI values are identical"

# ---- Bug 2: B-grade rate markup ----
echo ""
echo "[Bug2] B-grade rate markup: +0.005 (PL2) vs +0.050 (VT)"
PAYLOAD='{"creditScore":600,"monthlyIncome":10000,"existingMonthlyDebt":1000,"newMonthlyPayment":0,"employmentType":"EMPLOYED","requestedAmount":50000,"baseRate":0.0688}'
PL2_RATE=$(curl -s -X POST "$PL2/api/risk/calculate" -H "Content-Type: application/json" -d "$PAYLOAD" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('riskGrade','?'), d.get('recommendedRate','?'))")
VT_RATE=$(curl -s  -X POST "$VT/api/risk/calculate"  -H "Content-Type: application/json" -d "$PAYLOAD" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('riskGrade','?'), d.get('recommendedRate','?'))")
info "PL2: $PL2_RATE  |  VT: $VT_RATE"
[ "$PL2_RATE" != "$VT_RATE" ] && pass "Rate markup differs" || fail "Rate markup identical"

# ---- Bug 3: pagination totalElements ----
echo ""
echo "[Bug3] Pagination totalElements: real total (PL2) vs page size (VT)"
PL2_TOT=$(curl -s "$PL2/api/customers?page=0&size=5" | python3 -c "import json,sys; print(json.load(sys.stdin)['totalElements'])")
VT_TOT=$(curl -s  "$VT/api/customers?page=0&size=5"  | python3 -c "import json,sys; print(json.load(sys.stdin)['totalElements'])")
info "PL2 totalElements=$PL2_TOT  |  VT totalElements=$VT_TOT"
[ "$PL2_TOT" != "$VT_TOT" ] && pass "totalElements differs" || fail "totalElements identical"

# ---- Bug 4: application sort order ----
echo ""
echo "[Bug4] Application list sort: DESC (PL2) vs ASC (VT)"
PL2_IDS=$(curl -s "$PL2/api/applications?page=0&size=3" | python3 -c "import json,sys; print([x['id'] for x in json.load(sys.stdin)['content']])")
VT_IDS=$(curl -s  "$VT/api/applications?page=0&size=3"  | python3 -c "import json,sys; print([x['id'] for x in json.load(sys.stdin)['content']])")
info "PL2 first IDs=$PL2_IDS  |  VT first IDs=$VT_IDS"
[ "$PL2_IDS" != "$VT_IDS" ] && pass "Sort order differs" || fail "Sort order identical"

# ---- Bug 5: DTI missing new payment ----
echo ""
echo "[Bug5] DTI = (existing+new)/income (PL2) vs existing/income (VT)"
PAYLOAD='{"creditScore":750,"monthlyIncome":20000,"existingMonthlyDebt":2000,"newMonthlyPayment":3000,"employmentType":"EMPLOYED","requestedAmount":100000,"baseRate":0.0688}'
PL2_DTI=$(curl -s -X POST "$PL2/api/risk/calculate" -H "Content-Type: application/json" -d "$PAYLOAD" | python3 -c "import json,sys; print(json.load(sys.stdin)['dtiRatio'])")
VT_DTI=$(curl -s  -X POST "$VT/api/risk/calculate"  -H "Content-Type: application/json" -d "$PAYLOAD" | python3 -c "import json,sys; print(json.load(sys.stdin)['dtiRatio'])")
info "PL2 dtiRatio=$PL2_DTI  |  VT dtiRatio=$VT_DTI"
[ "$PL2_DTI" != "$VT_DTI" ] && pass "DTI differs" || fail "DTI identical"

# ---- Bug 6: missing totalInterestPaid field ----
echo ""
echo "[Bug6] Account summary: totalInterestPaid present (PL2) vs missing (VT)"
PL2_HAS=$(curl -s "$PL2/api/accounts/1/summary" | python3 -c "import json,sys; d=json.load(sys.stdin); print('yes' if 'totalInterestPaid' in d else 'no')")
VT_HAS=$(curl -s  "$VT/api/accounts/1/summary"  | python3 -c "import json,sys; d=json.load(sys.stdin); print('yes' if 'totalInterestPaid' in d else 'no')")
info "PL2 totalInterestPaid present=$PL2_HAS  |  VT totalInterestPaid present=$VT_HAS"
[ "$PL2_HAS" = "yes" ] && [ "$VT_HAS" = "no" ] && pass "Field missing in VT" || fail "Field presence identical"

# ---- Bug 7: approval rate denominator ----
echo ""
echo "[Bug7] Approval rate: decided-only denom (PL2) vs all-apps denom (VT)"
PL2_AR=$(curl -s "$PL2/api/applications/stats" | python3 -c "import json,sys; print(json.load(sys.stdin)['approvalRate'])")
VT_AR=$(curl -s  "$VT/api/applications/stats"  | python3 -c "import json,sys; print(json.load(sys.stdin)['approvalRate'])")
info "PL2 approvalRate=$PL2_AR  |  VT approvalRate=$VT_AR"
[ "$PL2_AR" != "$VT_AR" ] && pass "Approval rate differs" || fail "Approval rate identical"

# ---- Bug 8: grade A threshold 80 vs 75 ----
echo ""
echo "[Bug8] Grade A: score>=80 (PL2) vs score>=75 (VT)"
PAYLOAD='{"creditScore":700,"monthlyIncome":12000,"existingMonthlyDebt":0,"newMonthlyPayment":0,"employmentType":"EMPLOYED","requestedAmount":50000,"baseRate":0.0688}'
PL2_GR=$(curl -s -X POST "$PL2/api/risk/calculate" -H "Content-Type: application/json" -d "$PAYLOAD" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('riskScore','?'), d.get('riskGrade','?'))")
VT_GR=$(curl -s  -X POST "$VT/api/risk/calculate"  -H "Content-Type: application/json" -d "$PAYLOAD" | python3 -c "import json,sys; d=json.load(sys.stdin); print(d.get('riskScore','?'), d.get('riskGrade','?'))")
info "PL2: score/grade=$PL2_GR  |  VT: score/grade=$VT_GR"
[ "$PL2_GR" != "$VT_GR" ] && pass "Grade differs" || fail "Grade identical"

# ---- Bug 9: repayment schedule interest ----
echo ""
echo "[Bug9] Schedule period 2: amortized interest (PL2) vs simple interest (VT)"
PL2_INT=$(curl -s "$PL2/api/accounts/1/schedule" | python3 -c "import json,sys; data=json.load(sys.stdin); p2=[x for x in data if x.get('periodNumber')==2]; print(p2[0]['interestDue'] if p2 else 'N/A')")
VT_INT=$(curl -s  "$VT/api/accounts/1/schedule"  | python3 -c "import json,sys; data=json.load(sys.stdin); p2=[x for x in data if x.get('periodNumber')==2]; print(p2[0]['interestDue'] if p2 else 'N/A')")
info "PL2 period2 interest=$PL2_INT  |  VT period2 interest=$VT_INT"
[ "$PL2_INT" != "$VT_INT" ] && pass "Schedule interest differs" || fail "Schedule interest identical"

# ---- Bug 10: average outstanding denominator ----
echo ""
echo "[Bug10] Avg outstanding: all accounts (PL2) vs ACTIVE only (VT)"
PL2_AVG=$(curl -s "$PL2/api/accounts/stats" | python3 -c "import json,sys; print(json.load(sys.stdin)['avgOutstandingPrincipal'])")
VT_AVG=$(curl -s  "$VT/api/accounts/stats"  | python3 -c "import json,sys; print(json.load(sys.stdin)['avgOutstandingPrincipal'])")
info "PL2 avgOutstanding=$PL2_AVG  |  VT avgOutstanding=$VT_AVG"
[ "$PL2_AVG" != "$VT_AVG" ] && pass "Avg outstanding differs" || fail "Avg outstanding identical"

# ---- Summary ----
echo ""
echo "============================================================"
echo -e "  Results: ${GREEN}${PASS} PASSED${NC}  /  ${RED}${FAIL} FAILED${NC}  (total: $((PASS+FAIL)))"
echo "============================================================"
[ $FAIL -eq 0 ] && exit 0 || exit 1
