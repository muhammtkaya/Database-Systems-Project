import { useEffect, useState } from 'react';

export type ThemeMode = 'pastel' | 'material';

const KEY = 'hy-theme';

function readTheme(): ThemeMode {
  try {
    return localStorage.getItem(KEY) === 'material' ? 'material' : 'pastel';
  } catch {
    return 'pastel';
  }
}

/** Üst bardaki arayüz modu düğmesi: Pastel <-> Material arası geçiş yapar. */
export default function ThemeToggle() {
  const [mode, setMode] = useState<ThemeMode>(readTheme);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', mode);
    try {
      localStorage.setItem(KEY, mode);
    } catch {
      /* localStorage kullanılamıyorsa sorun değil, mod yine de uygulanır */
    }
  }, [mode]);

  const next: ThemeMode = mode === 'pastel' ? 'material' : 'pastel';
  const label = mode === 'pastel' ? 'Pastel' : 'Material';

  return (
    <button
      type="button"
      className="theme-toggle"
      onClick={() => setMode(next)}
      title={`Arayüz modu: ${label} · ${next === 'material' ? 'Material' : 'Pastel'}'e geç`}
      aria-label={`Arayüz modu ${label}. ${next === 'material' ? 'Material' : 'Pastel'} moduna geç`}
    >
      <span className="dot" aria-hidden="true" />
      {label}
    </button>
  );
}
