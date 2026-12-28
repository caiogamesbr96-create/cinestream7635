import React, { useState } from 'react';
import { Plus, Pencil, Trash2, LogOut, Check, X } from 'lucide-react';
import {
  MAX_PROFILES,
  PROFILE_AVATARS,
  ProfileAvatarId,
  THEME_PRESETS,
  ThemePreferences,
  ViewingProfile,
} from '../types/models';

interface ProfilePickerProps {
  profiles: ViewingProfile[];
  accountLabel: string;
  onSelectProfile: (profileId: string) => void;
  onSaveProfile: (profile: ViewingProfile) => void;
  onDeleteProfile: (profileId: string) => void;
  onSwitchAccount: () => void;
}

export const ProfilePicker: React.FC<ProfilePickerProps> = ({
  profiles,
  accountLabel,
  onSelectProfile,
  onSaveProfile,
  onDeleteProfile,
  onSwitchAccount,
}) => {
  const [manageMode, setManageMode] = useState(false);
  const [editing, setEditing] = useState<{
    id?: string;
    name: string;
    avatarId: ProfileAvatarId;
    theme: ThemePreferences;
  } | null>(null);

  const openNew = () => {
    setEditing({
      name: `Perfil ${profiles.length + 1}`,
      avatarId: PROFILE_AVATARS[profiles.length % PROFILE_AVATARS.length].id,
      theme: { isDarkMode: true, accentColor: '#E50914', backgroundColor: '#09090D' },
    });
  };

  const openEdit = (p: ViewingProfile) => {
    setEditing({
      id: p.id,
      name: p.name,
      avatarId: p.avatarId,
      theme: { ...p.themePreferences },
    });
  };

  const commitSave = () => {
    if (!editing) return;
    const cleanName = editing.name.trim() || 'Perfil';
    const existing = editing.id ? profiles.find((p) => p.id === editing.id) : undefined;
    const saved: ViewingProfile = existing
      ? { ...existing, name: cleanName, avatarId: editing.avatarId, themePreferences: editing.theme }
      : {
          id: `profile_${Date.now()}`,
          name: cleanName,
          avatarId: editing.avatarId,
          themePreferences: editing.theme,
          favorites: [],
          continueWatching: [],
        };
    onSaveProfile(saved);
    setEditing(null);
  };

  return (
    <div
      style={{
        minHeight: '100dvh',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 'calc(24px + var(--safe-top)) 20px calc(24px + var(--safe-bottom))',
        background: 'radial-gradient(circle at 50% 10%, var(--cs-primary-soft) 0%, var(--cs-bg) 52%)',
        gap: 24,
      }}
    >
      <div style={{ textAlign: 'center', display: 'flex', flexDirection: 'column', gap: 6 }}>
        <img
          src="./icons/cinestream-icon.jpg"
          alt="CineStream"
          style={{ width: 48, height: 48, borderRadius: 14, margin: '0 auto 4px', border: '1px solid var(--cs-border)' }}
        />
        <h1 className="font-display" style={{ fontSize: 28, fontWeight: 800 }}>
          {manageMode ? 'Gerenciar Perfis' : 'Quem está assistindo?'}
        </h1>
        <p style={{ margin: 0, fontSize: 13, color: 'var(--cs-text-muted)' }}>{accountLabel}</p>
      </div>

      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(124px, 148px))',
          justifyContent: 'center',
          gap: 16,
          width: '100%',
          maxWidth: 660,
        }}
      >
        {profiles.map((p) => {
          const av = PROFILE_AVATARS.find((a) => a.id === p.avatarId) ?? PROFILE_AVATARS[0];
          return (
            <button
              key={p.id}
              type="button"
              onClick={() => (manageMode ? openEdit(p) : onSelectProfile(p.id))}
              style={{
                background: 'var(--cs-surface-variant)',
                border: `2px solid ${manageMode ? 'var(--cs-primary)' : 'var(--cs-border)'}`,
                borderRadius: 18,
                padding: 16,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                gap: 10,
                position: 'relative',
              }}
            >
              <div
                style={{
                  width: 68,
                  height: 68,
                  borderRadius: 18,
                  background: `${p.themePreferences.accentColor}28`,
                  border: `2px solid ${p.themePreferences.accentColor}`,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  fontSize: 32,
                }}
              >
                {av.emoji}
              </div>
              <span style={{ fontWeight: 700, fontSize: 14, color: 'var(--cs-text)' }}>{p.name}</span>
              {manageMode && (
                <span
                  style={{
                    position: 'absolute',
                    top: 8,
                    right: 8,
                    width: 26,
                    height: 26,
                    borderRadius: 999,
                    background: 'var(--cs-primary)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    color: '#fff',
                  }}
                >
                  <Pencil size={13} />
                </span>
              )}
            </button>
          );
        })}

        {profiles.length < MAX_PROFILES && (
          <button
            type="button"
            onClick={openNew}
            style={{
              background: 'transparent',
              border: '2px dashed var(--cs-outline)',
              borderRadius: 18,
              padding: 16,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 10,
              color: 'var(--cs-text-muted)',
              minHeight: 132,
            }}
          >
            <Plus size={30} />
            <span style={{ fontSize: 13, fontWeight: 600 }}>Adicionar</span>
          </button>
        )}
      </div>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, justifyContent: 'center' }}>
        <button type="button" className="cs-btn-outline" onClick={() => setManageMode((v) => !v)}>
          {manageMode ? <Check size={16} /> : <Pencil size={16} />}
          <span>{manageMode ? 'Concluir' : 'Gerenciar Perfis'}</span>
        </button>
        <button type="button" className="cs-btn-outline" onClick={onSwitchAccount}>
          <LogOut size={16} />
          <span>Trocar Conta</span>
        </button>
      </div>

      {editing && (
        <div className="cs-modal-backdrop" onClick={() => setEditing(null)}>
          <div className="cs-modal-sheet" style={{ maxWidth: 460 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 14, overflowY: 'auto' }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <h3 className="font-display" style={{ fontSize: 18 }}>
                  {editing.id ? 'Editar Perfil' : 'Novo Perfil'}
                </h3>
                <button type="button" className="cs-icon-btn" onClick={() => setEditing(null)} aria-label="Fechar">
                  <X size={18} />
                </button>
              </div>

              <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontSize: 13 }}>
                <span style={{ color: 'var(--cs-text-muted)' }}>Nome do perfil</span>
                <input
                  className="cs-input"
                  value={editing.name}
                  maxLength={24}
                  onChange={(e) => setEditing({ ...editing, name: e.target.value })}
                />
              </label>

              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 8 }}>Avatar</div>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 8 }}>
                  {PROFILE_AVATARS.map((av) => (
                    <button
                      key={av.id}
                      type="button"
                      onClick={() => setEditing({ ...editing, avatarId: av.id })}
                      style={{
                        borderRadius: 12,
                        border: `2px solid ${editing.avatarId === av.id ? 'var(--cs-primary)' : 'var(--cs-border)'}`,
                        background: 'var(--cs-card)',
                        padding: 8,
                        fontSize: 22,
                      }}
                      aria-label={av.label}
                    >
                      {av.emoji}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 8 }}>Tema do perfil</div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {THEME_PRESETS.map((preset) => (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() =>
                        setEditing({
                          ...editing,
                          theme: {
                            ...editing.theme,
                            accentColor: preset.accent,
                            backgroundColor: editing.theme.isDarkMode ? preset.darkBg : preset.lightBg,
                          },
                        })
                      }
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: 6,
                        padding: '8px 12px',
                        borderRadius: 999,
                        border: `2px solid ${
                          editing.theme.accentColor.toLowerCase() === preset.accent.toLowerCase()
                            ? preset.accent
                            : 'var(--cs-border)'
                        }`,
                        background: 'var(--cs-card)',
                        fontSize: 12.5,
                        fontWeight: 600,
                      }}
                    >
                      <span style={{ width: 12, height: 12, borderRadius: 999, background: preset.accent }} />
                      {preset.name}
                    </button>
                  ))}
                </div>
              </div>

              <div style={{ display: 'flex', gap: 10, justifyContent: 'space-between', marginTop: 4 }}>
                {editing.id && profiles.length > 1 ? (
                  <button
                    type="button"
                    className="cs-btn-outline"
                    style={{ borderColor: 'var(--cs-error)', color: 'var(--cs-error)' }}
                    onClick={() => {
                      if (editing.id) onDeleteProfile(editing.id);
                      setEditing(null);
                    }}
                  >
                    <Trash2 size={16} /> Excluir
                  </button>
                ) : (
                  <span />
                )}
                <button type="button" className="cs-btn-primary" onClick={commitSave}>
                  <Check size={16} /> Salvar
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
