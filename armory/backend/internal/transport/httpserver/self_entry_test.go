package httpserver_test

import (
	"context"
	"net/http"
	"net/url"
	"strings"
	"testing"
)

func selfEntries(t *testing.T, a *app) int {
	t.Helper()
	var n int
	events, err := a.store.ListEvents(context.Background(), 100)
	if err != nil {
		t.Fatal(err)
	}
	for _, e := range events {
		if e.Type == "self_entry" {
			n++
		}
	}
	return n
}

func TestSelfEntryOffKeepsTheNormalFlow(t *testing.T) {
	a := newApp(t, true)
	got := a.browser(t).signIn(a.user.ID)
	if got["self_entry"] != false || a.hw.doorPulses() != 0 || selfEntries(t, a) != 0 {
		t.Fatalf("self_entry = %v, doors = %d, events = %d", got["self_entry"], a.hw.doorPulses(), selfEntries(t, a))
	}
}

func TestSelfEntryOnOpensTheDoorAndLogsIt(t *testing.T) {
	a := newApp(t, true)
	admin := a.browser(t)
	admin.adminSignIn()
	status, header, body := admin.do("POST", "/admin/self-entry", url.Values{"on": {"1"}}, map[string]string{"HX-Request": "true"})
	if status != http.StatusOK || header.Get("HX-Refresh") != "" || !strings.Contains(body, `aria-checked="true"`) {
		t.Fatalf("turn on: %d %s", status, body)
	}
	_, _, page := admin.do("GET", "/admin/users", nil, nil)
	if !strings.Contains(page, `aria-checked="true"`) {
		t.Fatal("People page does not show the switch on")
	}

	got := a.browser(t).signIn(a.user.ID)
	if got["self_entry"] != true || a.hw.doorPulses() != 1 || selfEntries(t, a) != 1 {
		t.Fatalf("self_entry = %v, doors = %d, events = %d", got["self_entry"], a.hw.doorPulses(), selfEntries(t, a))
	}
	if len(a.hw.unlocked()) != 0 {
		t.Fatalf("lockers unlocked: %v", a.hw.unlocked())
	}

	_, _, activity := admin.do("GET", "/admin/activity", nil, nil)
	if !strings.Contains(activity, "Self entry") {
		t.Fatal("Activity does not show the self entry")
	}

	admin.do("POST", "/admin/self-entry", url.Values{"on": {"0"}}, map[string]string{"HX-Request": "true"})
	if got := a.browser(t).signIn(a.user.ID); got["self_entry"] != false || a.hw.doorPulses() != 1 {
		t.Fatalf("after turning off: self_entry = %v, doors = %d", got["self_entry"], a.hw.doorPulses())
	}
}

func TestOnlyAnAdminCanFlipSelfEntry(t *testing.T) {
	a := newApp(t, true)
	user := a.browser(t)
	user.signIn(a.user.ID)
	if status, _, _ := user.do("POST", "/admin/self-entry", url.Values{"on": {"1"}}, nil); status == http.StatusOK {
		t.Fatal("a requester turned self entry on")
	}
	if on, _ := a.store.SelfEntryEnabled(context.Background()); on {
		t.Fatal("self entry is on")
	}
}
