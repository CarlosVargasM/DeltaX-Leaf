import unittest,base64
from server import validate
class TestField(unittest.TestCase):
    def data(self): return {"country":"PAN","question":"¿Qué ave es?","jpeg":base64.b64encode(b"\xff\xd8\xff\xd9").decode()}
    def test_panama(self): self.assertEqual(validate(self.data())["country"],"Panamá")
    def test_reject_bad_image(self):
        with self.assertRaises(ValueError): validate({**self.data(),"jpeg":"wrong"})
    def test_reject_bad_country(self):
        with self.assertRaises(ValueError): validate({**self.data(),"country":"US"})
