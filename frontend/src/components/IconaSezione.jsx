/**
 * Icona lineare SVG associata alle sezioni operative dell'interfaccia.
 */
export default function IconaSezione({
  percorso,
  isHome = false,
  size = 18,
  strokeWidth = 1.75,
  className = '',
}) {
  const props = {
    width: size,
    height: size,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth,
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    className: className || undefined,
    'aria-hidden': true,
  };

  if (isHome) {
    return (
      <svg {...props}>
        <path d="M3 10.5 12 3l9 7.5" />
        <path d="M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5" />
      </svg>
    );
  }
  if (percorso.includes('/richieste')) {
    return (
      <svg {...props}>
        <path d="M14 2H7a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7z" />
        <path d="M14 2v5h5" />
        <path d="M9 13h6" />
        <path d="M9 17h4" />
      </svg>
    );
  }
  if (percorso.includes('/abitazione')) {
    return (
      <svg {...props}>
        <path d="M4 21V9l8-6 8 6v12" />
        <path d="M9 21v-7h6v7" />
        <path d="M2 21h20" />
      </svg>
    );
  }
  if (percorso.includes('/proposte')) {
    return (
      <svg {...props}>
        <path d="M7 10h10l-3-3" />
        <path d="M17 14H7l3 3" />
        <rect x="3" y="4" width="18" height="16" rx="2" />
      </svg>
    );
  }
  if (percorso.includes('/convivenz')) {
    return (
      <svg {...props}>
        <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
        <circle cx="9" cy="7" r="3" />
        <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
        <path d="M16 3.13a3 3 0 0 1 0 5.75" />
      </svg>
    );
  }
  return (
    <svg {...props}>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 8v4l2.5 2.5" />
    </svg>
  );
}
