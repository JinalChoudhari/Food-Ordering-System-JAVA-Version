# FoodSlot — endpoint reference

All state-changing requests (`POST`) require a CSRF token: HTML forms get it automatically
(Thymeleaf); JavaScript sends it in the `X-CSRF-TOKEN` header (read from `<meta name="_csrf">`).
Each portal has its own session; unauthenticated requests are redirected to that portal's login page.

Errors from the JSON endpoints use the shape `{"error": "message"}` with a matching HTTP status
(400 validation, 404 not found, 409 conflict such as full slot / duplicate, 429 rate limited).

## Public

| Method | Path | Description |
|---|---|---|
| GET | `/` | Landing page |
| GET / POST | `/user/login` | Customer login page / processing (rate limited) |
| GET / POST | `/user/register` | Customer registration |
| GET / POST | `/restaurant-admin/login` | Restaurant admin login |
| GET / POST | `/system-admin/login` | System admin login |

## Customer portal (role `CUSTOMER`)

| Method | Path | Description |
|---|---|---|
| GET | `/user/dashboard?location_id=` | Location picker + restaurant listing |
| GET | `/user/menu?restaurant_id=&location_id=` | Menu, slot selection, cart |
| GET | `/user/orders` | My orders |
| GET | `/user/orders/{id}` | Order confirmation / receipt (own orders only) |
| POST | `/user/logout` | Logout |
| GET | `/user/check-slot?restaurant_id=` | **JSON** — bookable slots with remaining capacity |
| POST | `/user/place-order` | **JSON** — place an order |
| POST | `/user/cancel-order` | **JSON** — cancel own pending order |

`GET /user/check-slot` → `{"restaurant_id":1,"slots":[{"slot_id":7,"date":"2026-12-15","date_label":"Tue, 15 Dec","start":"12:00 PM","end":"1:00 PM","remaining":8,"is_full":false}]}`

`POST /user/place-order`

```json
{ "restaurant_id": 1, "location_id": 1, "slot_id": 7, "notes": "less spicy",
  "items": [ { "item_id": 3, "quantity": 2 } ] }
```
→ `{"success":true,"order_id":42,"total":560.00,"redirect":"/user/orders/42"}`
Prices are **never** read from the request.

`POST /user/cancel-order` `{"order_id": 42}` → `{"success":true,"message":"Order cancelled successfully."}`

## Restaurant admin portal (role `RESTAURANT_ADMIN`, own restaurant only)

| Method | Path | Description |
|---|---|---|
| GET | `/restaurant-admin/dashboard` | Today's overview |
| GET | `/restaurant-admin/orders?status=&date=` | Orders (default: last 7 days and later) |
| GET | `/restaurant-admin/orders/{id}` | Order detail |
| GET | `/restaurant-admin/orders/{id}/items` | **JSON** `{"items":[{item_name,quantity,unit_price,subtotal}]}` |
| POST | `/restaurant-admin/orders/status` | **JSON** `{"order_id":42,"status":"confirmed"}` → `{"success":true}` |
| GET / POST | `/restaurant-admin/timeslots` | List / add slot (`slotDate, startTime, endTime, maxOrders`) |
| POST | `/restaurant-admin/timeslots/{id}/toggle` · `/delete` | Open/close · delete |
| GET / POST | `/restaurant-admin/menu-items[?edit=id]` | List / add item |
| POST | `/restaurant-admin/menu-items/{id}/edit` · `/toggle` · `/delete` | Edit · show/hide · delete |
| GET / POST | `/restaurant-admin/categories[?edit=id]` | List / add category |
| POST | `/restaurant-admin/categories/{id}/edit` · `/delete` | Rename · delete |
| POST | `/restaurant-admin/logout` | Logout |

Order statuses: `pending → confirmed → preparing → ready → completed`, or `cancelled`.
Completed and cancelled orders cannot be changed.

## System admin portal (role `SYSTEM_ADMIN`)

| Method | Path | Description |
|---|---|---|
| GET | `/system-admin/dashboard` | Platform statistics |
| GET | `/system-admin/orders?status=&restaurant_id=&date=` | All orders (latest 200) |
| GET | `/system-admin/orders/{id}` | Order detail |
| GET / POST | `/system-admin/restaurants[?edit=id]` | List / add restaurant |
| POST | `/system-admin/restaurants/{id}/edit` · `/toggle` · `/delete` | Edit · enable/disable · delete |
| GET / POST | `/system-admin/locations[?edit=id]` | List / add location |
| POST | `/system-admin/locations/{id}/edit` · `/delete` | Edit · delete |
| GET / POST | `/system-admin/admins[?edit=id]` | List / create restaurant admin |
| POST | `/system-admin/admins/{id}/edit` · `/delete` | Edit (optional new password) · delete |
| GET | `/system-admin/customers?q=` | Search customers |
| GET | `/system-admin/customers/{id}` | Customer details + order history |
| POST | `/system-admin/logout` | Logout |
