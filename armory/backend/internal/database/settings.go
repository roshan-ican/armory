package database

import (
	"context"
	"database/sql"
	"errors"
)

func (s *Store) SelfEntryEnabled(ctx context.Context) (bool, error) {
	var value string
	err := s.db.QueryRowContext(ctx, "SELECT value FROM settings WHERE key = 'self_entry'").Scan(&value)

	if errors.Is(err, sql.ErrNoRows) {
		return false, nil
	}
	if err != nil {
		return false, err
	}
	return value == "1", nil
}

func (s *Store) SetSelfEntry(ctx context.Context, on bool) error {
	value := "0"
	if on {
		value = "1"
	}
	_, err := s.db.ExecContext(ctx, `INSERT INTO settings (key, value) VALUES ('self_entry', ?)
		ON CONFLICT (key) DO UPDATE SET value = excluded.value`, value)
	return err
}

func (s *Store) LogSelfEntry(ctx context.Context, userID int64) error {
	_, err := s.db.ExecContext(ctx,
		"INSERT INTO events (occurred_at, type, user_id, details) VALUES (?, 'self_entry', ?, 'door opened by face')", now(), userID)
	return err
}
