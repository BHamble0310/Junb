import requests

url = "http://dc.jetmobo.com/api/dataQuery/query"
payload = {
    "pageNo": 1,
    "pageSize": 1,
    "tableName": "TM_INSURE_TAIKANG_FUNNEL_NEW",
    "distinct": False,
    "queryItems": [
        {"fieldName": "calculate_date", "operator": "=", "value": "2026-01-20"}
    ]
}

headers = {"Content-Type": "application/json"}


resp = requests.post(url, json=payload, headers=headers)
print(resp.json())