import pathlib, unittest
base=pathlib.Path(__file__).resolve().parent.parent
class T(unittest.TestCase):
 def test_files(self):
  for f in ["index.html","js/app.js","manifest.webmanifest","sw.js","version.json","privacidade.html","icons/icon.svg"]:
   self.assertTrue((base/f).exists(),f)
 def test_version(self):
  self.assertIn("1.2.5",(base/"version.json").read_text())
  self.assertIn("1.2.5",(base/"js/app.js").read_text())
 def test_features(self):
  s=(base/"index.html").read_text()
  for word in ["Mundo","Cronômetro","Alarme","Temporizador","Favoritos"]:
   self.assertIn(word,s)
  a=(base/"js/app.js").read_text()
  for word in ["Europe/Lisbon","Asia/Tokyo","editAlarm","checkAlarms"]:
   self.assertIn(word,a)
if __name__=="__main__": unittest.main()
