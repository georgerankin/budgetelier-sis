# SIS API contract

## Request

`POST /v1/statements/parse`
`Content-Type: multipart/form-data`

| Part      | Type             | Required | Description                    |
|-----------|------------------|----------|--------------------------------|
| `file`    | `text/csv`       | yes      | One CSV export                 |
| `context` | `application/json` | yes    | The user's accounts, categories and keywords |

### `context` example

```json

{
    "bank_accounts": [
        {"id": 0, "account_name": "Main Account", "account_type": "checking", "iban": "DE00000000000000000001" },
        {"id": 1, "account_name": "Holiday Savings", "account_type": "savings", "iban": null }
    ],
    "categories": [
        {"id": 0, "type": "income", "name": "salary"},
        {"id": 4, "type": "expenses", "name": "rent"},
        {"id": 20, "type": "savings", "name": "emergency"}
    ],
    "keywords": [
        {"keyword": "employer", "category_id": 0},
        {"keyword": "landlord", "category_id": 4}
    ]
}
```

- `iban` is a string or `null`. If it is `null`, the SIS falls back to matching on `account_name`.
- `account_type` is a string or `null`.
- A transfer between two of the user's own accounts is always returned, flagged as internal with a reason.
- If the matched partner account's `account_type` is `savings`, the suggested type is `savings`. The SIS only knows the partner account, never which account the statement came from. The `amount` keeps its sign exactly as it appears on the statement.
- Any other internal transfer, including when `account_type` is `null` or empty: no suggested type, and Budgetelier leaves it out of saving by default.
- The API caller is responsible for the amount's storage, regardless of whether its positive or negative

## Response

`200 OK` with `Content-Type: application/json`

```json
{
    "transactions": [
        {
            "source_row": 2,
            "booking_date": "2026-03-01",
            "value_date": "2026-03-01",
            "partner_name": "Example Landlord",
            "partner_iban": "DE00000000000000000099",
            "payment_reference": "March rent landlord",
            "amount": "-800.00",
            "suggested_category_id": 4,
            "category_name": "rent",
            "matched_keyword": "landlord",
            "suggested_type": "expenses",
            "is_internal_transfer": false,
            "internal_transfer_reason": null,
            "fingerprint": "placeholder-fingerprint-1"
        },
        {
            "source_row": 3,
            "booking_date": "2026-03-02",
            "value_date": "2026-03-02",
            "partner_name": "Holiday Savings",
            "partner_iban": null,
            "payment_reference": "Monthly transfer",
            "amount": "-100.00",
            "suggested_category_id": null,
            "category_name": "Uncategorized",
            "matched_keyword": null,
            "suggested_type": "savings",
            "is_internal_transfer": true,
            "internal_transfer_reason": "Partner name matches one of your accounts",
            "fingerprint": "placeholder-fingerprint-2"
        }
    ],
    "unparsed": [
        { 
            "source_row": 4, 
            "reason": "Invalid amount" 
        }
    ]
}
```

- `source_row` is the line number in the CSV, where the header is row 1.
- `amount` is a decimal string, signed exactly as it appears on the bank statement. Budgetelier is responsible for converting it for storage.

### Keyword categorization

- A keyword matches when the `payment_reference` contains it, ignoring case. If nothing in the reference matches, the SIS searches `partner_name` instead.
- When several keywords match, the longest one wins. On a tie of equal length, the one listed first in `context.keywords` wins, so send keywords in a stable order (for example by id).
- `matched_keyword` is the keyword exactly as the user saved it.
- Blank keywords are ignored. A `null` reference or partner name is skipped.
- No match, or a matching keyword whose `category_id` isn't in `context.categories`, gives `suggested_category_id: null`, `category_name: "Uncategorized"` and `matched_keyword: null`.

### Suggested type

`suggested_type` is `"income"`, `"expenses"`, `"savings"` or `null`. The first rule that applies wins:

| # | Row | `suggested_type` |
|---|-----|------------------|
| 1 | Internal transfer, and the matched partner account's `account_type` is `savings` | `"savings"` |
| 2 | Any other internal transfer | `null` |
| 3 | Not a transfer, and a keyword matched a category | that category's `type` |
| 4 | Not a transfer, and no category matched | `null`. The user picks the type during review. |

The transfer rules come before the category: a transfer's type never comes from its category.

## Errors

If the whole request can't be processed, the SIS returns an error instead of a partial result. The message never includes CSV contents.

| Situation | Status |
|-----------|--------|
| The `file` or `context` part is missing | `400 Bad Request` |
| `context` isn't valid JSON or doesn't match the expected shape | `400 Bad Request` |
| `file` isn't a readable CSV, or is missing a required column | `400 Bad Request` |

```json
{ "error": "The CSV is missing required columns: Booking Date, Amount (EUR)" }
```

API Caller decides how to show the error to the user.



