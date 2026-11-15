import copy
import unittest
from server import Api, ApiError, demo_outfit, validate_context, validate_outfit


class FakeGateway:
    enabled = True
    def __init__(self, output=None, error=None):
        self.output, self.error, self.calls = output, error, []
    def complete(self, context, message, structured=False):
        self.calls.append((copy.deepcopy(context), message, structured))
        if self.error:
            raise self.error
        return self.output


class ApiTest(unittest.TestCase):
    def setUp(self):
        self.context = {"inventory": [{"id": "shirt", "name": "白衬衫", "category": "TOP", "color": "白色"},
                                      {"id": "trousers", "name": "西裤", "category": "BOTTOM", "color": "黑色"}],
                        "preferences": ["只用已有衣服"], "scene": "日常通勤", "style": "高知感"}

    def test_demo_references_only_existing_items_and_handles_empty_inventory(self):
        context = validate_context(self.context)
        result = demo_outfit(context)
        self.assertEqual(result["item_ids"], ["shirt", "trousers"])
        self.assertTrue(result["demo"])
        validate_outfit(result, context["inventory"])
        context["inventory"] = []
        self.assertEqual(demo_outfit(context)["item_ids"], [])
        self.assertTrue(demo_outfit(context)["gaps"])

    def test_invalid_reference_and_incomplete_result_are_rejected(self):
        result = demo_outfit(validate_context(self.context))
        for field, value in [("item_ids", ["fake-item"]), ("alternative_ids", ["shirt", "shirt"]), ("reason", "")]:
            modified = dict(result, **{field: value})
            with self.assertRaises(ApiError):
                validate_outfit(modified, self.context["inventory"])

    def test_online_receives_current_inventory_and_explicit_preferences_without_photos(self):
        result = demo_outfit(validate_context(self.context))
        gateway = FakeGateway(result)
        api = Api(gateway)
        payload = dict(self.context, photo="PRIVATE_IMAGE", height=165, api_key="PRIVATE_KEY")
        response = api.dispatch("/v1/outfits", payload)
        self.assertFalse(response["demo"])
        sent = gateway.calls[0][0]
        self.assertEqual(sent["inventory"][0]["id"], "shirt")
        self.assertEqual(sent["preferences"], ["只用已有衣服"])
        self.assertNotIn("photo", sent); self.assertNotIn("height", sent); self.assertNotIn("api_key", sent)

    def test_retry_is_idempotent_and_conflicting_ids_are_rejected(self):
        gateway = FakeGateway("已有物品建议")
        api = Api(gateway)
        request = dict(self.context, request_id="one-request", message="今天想低调一点")
        self.assertEqual(api.dispatch("/v1/chat", request), api.dispatch("/v1/chat", request))
        self.assertEqual(len(gateway.calls), 1)
        with self.assertRaises(ApiError) as error:
            api.dispatch("/v1/chat", dict(request, message="另一条信息"))
        self.assertEqual(error.exception.status, 409)

    def test_upstream_timeout_and_rate_limit_remain_retryable_errors(self):
        for status in (429, 504, 502):
            api = Api(FakeGateway(error=ApiError(status, "upstream_failure")))
            with self.assertRaises(ApiError) as error:
                api.dispatch("/v1/chat", dict(self.context, message="搭配", request_id="retry"))
            self.assertEqual(error.exception.status, status)

    def test_duplicate_inventory_id_and_oversized_input_are_rejected(self):
        payload = copy.deepcopy(self.context)
        payload["inventory"].append(payload["inventory"][0])
        with self.assertRaises(ApiError):
            validate_context(payload)
        with self.assertRaises(ApiError):
            Api(FakeGateway()).dispatch("/v1/chat", dict(self.context, message="x" * 2001, request_id="x"))


if __name__ == "__main__":
    unittest.main()
