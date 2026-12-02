package database

import (
	"context"
	"testing"

	"armory/internal/models"
)

func TestSelfEntryStartsOffAndCanBeToggled(t *testing.T) {
	ctx := context.Background()
	store := newTestStore(t)

	on, err := store.SelfEntryEnabled(ctx)
	if err != nil || on {
		t.Fatalf("fresh database: on = %v, err = %v, want off", on, err)
	}
	for _, want := range []bool{true, true, false, true} {
		if err := store.SetSelfEntry(ctx, want); err != nil {
			t.Fatal(err)
		}
		if got, err := store.SelfEntryEnabled(ctx); err != nil || got != want {
			t.Fatalf("after SetSelfEntry(%v): got %v, err %v", want, got, err)
		}
	}
}

func TestLogSelfEntryWritesAnEventForThePerson(t *testing.T) {
	ctx := context.Background()
	store := newTestStore(t)
	u, err := store.CreateUser(ctx, models.User{Name: "Salim", ServiceNo: "S1", Role: models.RoleRequester})
	if err != nil {
		t.Fatal(err)
	}
	if err := store.LogSelfEntry(ctx, u.ID); err != nil {
		t.Fatal(err)
	}
	var n int
	if err := store.db.QueryRowContext(ctx, "SELECT COUNT(*) FROM events WHERE type = 'self_entry' AND user_id = ?", u.ID).Scan(&n); err != nil {
		t.Fatal(err)
	}
	if n != 1 {
		t.Fatalf("self_entry events = %d, want 1", n)
	}
}
