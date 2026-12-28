import React, { useState } from 'react';
import { QrCode, Smartphone, UserCheck, AlertTriangle, RefreshCw, LogIn, ArrowLeft } from 'lucide-react';
import { APP_VERSION } from '../types/models';

interface WelcomeAuthScreenProps {
  isSigningIn: boolean;
  error?: string | null;
  onGoogleSignIn: () => void;
  onPairWithCode: () => void;
  onContinueGuest: () => void;
}

export const WelcomeAuthScreen: React.FC<WelcomeAuthScreenProps> = ({
  isSigningIn,
  error,
  onGoogleSignIn,
  onPairWithCode,
  onContinueGuest,
}) => {
  const [showGuestWarn, setShowGuestWarn] = useState(false);

  return (
    <div
      style={{
        minHeight: '100dvh',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 'calc(24px + var(--safe-top)) calc(20px + var(--safe-right)) calc(24px + var(--safe-bottom)) calc(20px + var(--safe-left))',
        background:
          'radial-gradient(circle at 50% 0%, var(--cs-primary-soft) 0%, var(--cs-bg) 55%)',
      }}
    >
      <div style={{ width: '100%', maxWidth: 430, display: 'flex', flexDirection: 'column', gap: 18 }}>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center', gap: 10 }}>
          <img
            src="./icons/cinestream-icon.jpg"
            alt="CineStream"
            style={{
              width: 82,
              height: 82,
              borderRadius: 20,
              border: '1px solid var(--cs-border)',
              boxShadow: '0 14px 36px rgba(0,0,0,0.45)',
              objectFit: 'cover',
            }}
          />
          <h1 className="font-display" style={{ fontSize: 32, fontWeight: 800, letterSpacing: '-0.03em' }}>
            CineStream
          </h1>
          <span
            className="cs-badge"
            style={{ background: 'var(--cs-primary-soft)', color: 'var(--cs-primary)', border: '1px solid var(--cs-primary)' }}
          >
            iOS &amp; iPadOS • v{APP_VERSION}
          </span>
          <p style={{ margin: 0, color: 'var(--cs-text-muted)', fontSize: 14, lineHeight: 1.5 }}>
            Filmes, séries e animes com addons Stremio, sincronização em nuvem e player otimizado para iPhone e iPad.
          </p>
        </div>

        <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 12, padding: 18 }}>
          <button
            type="button"
            className="cs-btn-primary"
            disabled={isSigningIn}
            onClick={onGoogleSignIn}
            style={{ width: '100%' }}
          >
            {isSigningIn ? <span className="cs-spinner" style={{ width: 18, height: 18, borderWidth: 2 }} /> : <LogIn size={18} />}
            <span>{isSigningIn ? 'Conectando...' : 'Entrar com Google'}</span>
          </button>

          <button
            type="button"
            className="cs-btn-outline"
            onClick={onPairWithCode}
            style={{ width: '100%' }}
          >
            <QrCode size={18} />
            <span>Conectar com Código / QR (Android ↔ iOS)</span>
          </button>

          <button
            type="button"
            className="cs-btn-outline"
            onClick={() => setShowGuestWarn(true)}
            style={{ width: '100%', background: 'transparent', borderColor: 'var(--cs-border)' }}
          >
            <UserCheck size={18} />
            <span>Continuar como Convidado (Offline)</span>
          </button>

          {error && (
            <div
              style={{
                padding: '10px 12px',
                borderRadius: 10,
                background: 'rgba(239,68,68,0.12)',
                border: '1px solid rgba(239,68,68,0.4)',
                color: '#fca5a5',
                fontSize: 12.5,
                lineHeight: 1.4,
              }}
            >
              {error}
            </div>
          )}

          <p style={{ margin: '4px 0 0', fontSize: 11.5, color: 'var(--cs-text-muted)', lineHeight: 1.45, textAlign: 'center' }}>
            Nota iOS: Em apps compilados sem conta Apple paga (sideload), caso o popup do Google seja bloqueado pelo WebView, use o modo <strong>Código / QR</strong> ou <strong>Convidado</strong>.
          </p>
        </div>

        <p style={{ margin: 0, textAlign: 'center', fontSize: 11.5, color: 'var(--cs-text-muted)' }}>
          CineStream v{APP_VERSION} • github.com/caiogamesbr96-create/cinestream
        </p>
      </div>

      {showGuestWarn && (
        <div className="cs-modal-backdrop" onClick={() => setShowGuestWarn(false)}>
          <div className="cs-modal-sheet" style={{ maxWidth: 420 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10, color: 'var(--cs-amber)' }}>
                <AlertTriangle size={22} />
                <h3 className="font-display" style={{ fontSize: 18 }}>Modo Convidado</h3>
              </div>
              <p style={{ margin: 0, fontSize: 13.5, color: 'var(--cs-text-soft)', lineHeight: 1.5 }}>
                Seus addons, perfis, favoritos e histórico ficam salvos localmente neste iPhone/iPad, mas não serão sincronizados automaticamente na nuvem até você entrar com Google ou parear um dispositivo.
              </p>
              <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
                <button type="button" className="cs-btn-outline" onClick={() => setShowGuestWarn(false)}>
                  Cancelar
                </button>
                <button
                  type="button"
                  className="cs-btn-primary"
                  onClick={() => {
                    setShowGuestWarn(false);
                    onContinueGuest();
                  }}
                >
                  Continuar
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

interface PairingCodeScreenProps {
  code: string;
  statusMessage: string;
  isWaiting: boolean;
  onRefreshCode: () => void;
  onCancel: () => void;
}

export const PairingCodeScreen: React.FC<PairingCodeScreenProps> = ({
  code,
  statusMessage,
  isWaiting,
  onRefreshCode,
  onCancel,
}) => {
  const qrPayload = encodeURIComponent(`cinestream://pair?code=${code}`);
  const qrImageUrl = `https://api.qrserver.com/v1/create-qr-code/?size=220x220&margin=8&data=${qrPayload}`;

  return (
    <div
      style={{
        minHeight: '100dvh',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 'calc(24px + var(--safe-top)) 20px calc(24px + var(--safe-bottom))',
        background: 'var(--cs-bg)',
      }}
    >
      <div className="cs-card" style={{ width: '100%', maxWidth: 440, padding: 22, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 16, textAlign: 'center' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--cs-primary)' }}>
          <Smartphone size={22} />
          <h2 className="font-display" style={{ fontSize: 21 }}>Conectar Conta</h2>
        </div>

        <p style={{ margin: 0, fontSize: 13.5, color: 'var(--cs-text-muted)', lineHeight: 1.5 }}>
          Abra o CineStream no outro aparelho logado, vá em <strong>Configurações → Conectar TV/iPhone</strong> e digite o código abaixo (ou escaneie o QR Code):
        </p>

        <div
          style={{
            padding: 12,
            borderRadius: 16,
            background: '#ffffff',
            border: '1px solid var(--cs-border)',
          }}
        >
          <img
            src={qrImageUrl}
            alt={`QR Code ${code}`}
            width={180}
            height={180}
            style={{ display: 'block', borderRadius: 8 }}
          />
        </div>

        <div
          style={{
            fontFamily: 'Outfit, monospace',
            fontSize: 34,
            fontWeight: 800,
            letterSpacing: '0.16em',
            color: 'var(--cs-text)',
            padding: '10px 20px',
            borderRadius: 14,
            background: 'var(--cs-card)',
            border: '1px solid var(--cs-primary)',
          }}
        >
          {code}
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13, color: 'var(--cs-text-soft)' }}>
          {isWaiting && <span className="cs-spinner" style={{ width: 16, height: 16, borderWidth: 2 }} />}
          <span>{statusMessage}</span>
        </div>

        <div style={{ display: 'flex', gap: 10, width: '100%' }}>
          <button type="button" className="cs-btn-outline" onClick={onCancel} style={{ flex: 1 }}>
            <ArrowLeft size={16} /> Voltar
          </button>
          <button type="button" className="cs-btn-primary" onClick={onRefreshCode} style={{ flex: 1 }}>
            <RefreshCw size={16} /> Novo Código
          </button>
        </div>
      </div>
    </div>
  );
};
