# SeatWise — Test Strategy Matrix

This matrix connects important test factors to project phases. It is a lightweight project-specific version of the test strategy matrix discussed in the course.

| Test factor | Requirements | Design | Code review | Unit test | Integration/API test | System/review |
|---|---|---|---|---|---|---|
| Capacity correctness | Define valid range 1–1000 | BVA/EP table | Check `@Min`, `@Max`, seat comparison | Decision branch tests | CSV-driven POST tests | Demonstrate full event lifecycle |
| Duplicate prevention | One email per event | Normalize-before-compare rule | Check unique constraint and service order | Mock repository and rules | Case/whitespace duplicate test | Verify user receives conflict |
| Waitlist order | Earliest waitlisted promoted | Order by registered time then ID | Check repository method | Promotion interaction test | Cancel-and-promote workflow | Inspect resulting registration list |
| Event availability | Only OPEN future events accept registration | Decision table/tree | Check state and time rule | Closed/past branch tests | Close event, then attempt registration | Demonstrate rejected registration |
| Error quality | Predictable 400/404/409 behavior | API error schema | Review exception advice | Exception assertions | JSON status/body assertions | Confirm behavior through UI/API |
| Regression safety | Keep critical behavior stable | Test catalog and traceability | Peer review | Rerun unit suite | Rerun API suite | GitHub Actions on PR |

## Priority order

1. Prevent incorrect seat allocation and duplicate registrations.
2. Ensure cancellation and promotion preserve the waitlist order.
3. Reject invalid or closed-event registrations.
4. Return correct and understandable API errors.
5. Verify listing, filtering, and demonstration UI behavior.
