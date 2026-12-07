import tempfile
import unittest
from pathlib import Path
from model_preflight import inventory
class ModelTests(unittest.TestCase):
    def test_local_inventory_does_not_claim_inference(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)
            (p/"config.json").write_text('{"model_type":"fixture"}')
            (p/"model.safetensors").write_bytes(b"x"*2048)
            r=inventory("sam3",p)
            self.assertFalse(r["inference_verified"])
            self.assertFalse(r["official_checksum_verified"])
            self.assertEqual(r["files"][0]["size_bytes"],2048)
    def test_missing_weights(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)
            (p/"config.json").write_text("{}")
            with self.assertRaises(ValueError): inventory("dinov3-s",p)
