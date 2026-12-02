package live

import "testing"

func TestSpeechInPicksArabicOnlyWhenAsked(t *testing.T) {
	line := Speech{En: "Slot 1 is correct.", Ar: "الخانة 1 صحيحة."}
	if got := line.In("ar"); got != line.Ar {
		t.Fatalf("ar = %q", got)
	}
	for _, lang := range []string{"", "en", "fr"} {
		if got := line.In(lang); got != line.En {
			t.Fatalf("%q = %q, want English", lang, got)
		}
	}
}

func TestSpeechWithoutArabicFallsBackToEnglish(t *testing.T) {
	if got := (Speech{En: "hello"}).In("ar"); got != "hello" {
		t.Fatalf("got %q", got)
	}
}

func TestSpeakCarriesBothLanguages(t *testing.T) {
	h := NewHub()
	ch, cancel := h.SubscribeSpeech()
	defer cancel()
	h.Speak(Speech{En: "a", Ar: "ب"})
	select {
	case line := <-ch:
		if line.En != "a" || line.Ar != "ب" {
			t.Fatalf("got %+v", line)
		}
	default:
		t.Fatal("nothing spoken")
	}
}

func TestSayIsEnglishOnly(t *testing.T) {
	h := NewHub()
	ch, cancel := h.SubscribeSpeech()
	defer cancel()
	h.Say("hello")
	if line := <-ch; line.En != "hello" || line.Ar != "" {
		t.Fatalf("got %+v", line)
	}
}
