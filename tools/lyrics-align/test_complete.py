"""Safety contracts for catalogue matching and preservation; no network or real lyrics."""
import unittest
import align
from complete import candidate_score
from inventory import kind

class Contracts(unittest.TestCase):
    def setUp(self):
        self.track={'title':'Example Song (feat. Guest)','artist':'Example Artist & Guest','album':'Example Album','durationMs':180000}
        self.entry={'trackName':'Example Song','artistName':'Example Artist','albumName':'Example Album','duration':180,'plainLyrics':'Test words'}
    def test_correct_recording(self):self.assertIsNotNone(candidate_score(self.track,self.entry))
    def test_wrong_artist(self):self.assertIsNone(candidate_score(self.track,dict(self.entry,artistName='Somebody Else')))
    def test_wrong_duration(self):self.assertIsNone(candidate_score(self.track,dict(self.entry,duration=210)))
    def test_wrong_version(self):self.assertIsNone(candidate_score(dict(self.track,title='Example Song (Remix)'),self.entry))
    def test_numeric_artist_needs_album(self):
        track=dict(self.track,artist='123456')
        self.assertIsNotNone(candidate_score(track,self.entry))
        self.assertIsNone(candidate_score(track,dict(self.entry,albumName='Unrelated')))
    def test_partial_is_not_complete(self):
        self.assertEqual(kind({'source':'file','lrc':'[00:01.00]<00:01.10>One\n[00:03.00]Two'}),'partial_word')
    def test_preserves_existing_word_times(self):
        class NeverMatches:
            def line(self,*a,**kw):return None
        original='[00:01.00]<00:01.12>Hello <00:01.83>there<00:02.10>'
        result,placed,total=align.enhance(NeverMatches(),None,{'lrc':original+'\n[00:03.00]Another line\n'},6000)
        self.assertIn(original,result);self.assertEqual((placed,total),(1,2));self.assertIn('[00:03.00]Another line',result)
    def test_romanization_and_original_script(self):
        self.assertEqual(align.norm('Café'),'cafe');self.assertTrue(align.norm('നിലാവ്'));self.assertTrue(align.norm('दिल'))
        text=align.line_body(['നിലാവ്'],[1000],{0:(align.norm('നിലാവ്'),[1000]*len(align.norm('നിലാവ്')),1500)},{0},True)
        self.assertIn('നിലാവ്',text)

if __name__=='__main__':unittest.main()
