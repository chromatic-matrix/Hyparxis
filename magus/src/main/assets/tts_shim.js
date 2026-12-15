// Gives the page the Web Speech API (speechSynthesis + SpeechSynthesisUtterance) backed by native Android
// text-to-speech (MagusTTS bridge). Loaded first; does nothing outside the app, where the browser's own API is used.
(function () {
  if (!window.MagusTTS) return;
  var pending = {}, n = 0, voicesCb = null;
  window.__ttsDone = function (id, err) {
    var u = pending[id]; delete pending[id]; if (!u) return;
    if (err) { if (u.onerror) u.onerror({ error: err }); } else if (u.onend) u.onend({});
  };
  window.__ttsVoices = function () { if (voicesCb) try { voicesCb(); } catch (e) {} };
  function Utterance(text) { this.text = text; this.rate = 1; this.pitch = 1; this.volume = 1; this.voice = null; this.onend = null; this.onerror = null; }
  var synth = {
    getVoices: function () { try { return JSON.parse(MagusTTS.voices()); } catch (e) { return []; } },
    speak: function (u) {
      if (!MagusTTS.available()) { if (u.onerror) u.onerror({ error: 'no speech engine' }); return; }
      var id = 'u' + (++n); pending[id] = u;
      MagusTTS.speak(String(u.text), +u.rate || 1, +u.pitch || 1, u.volume == null ? 1 : +u.volume, u.voice ? u.voice.name : '', id);
    },
    cancel: function () { pending = {}; MagusTTS.stop(); },
    get onvoiceschanged() { return voicesCb; }, set onvoiceschanged(f) { voicesCb = f; }
  };
  try { Object.defineProperty(window, 'speechSynthesis', { value: synth, configurable: true, writable: true }); } catch (e) { window.speechSynthesis = synth; }
  window.SpeechSynthesisUtterance = Utterance;
})();
