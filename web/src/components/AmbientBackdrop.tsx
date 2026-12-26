import { AmbientPalette } from '../types';

interface Props {
  palette: AmbientPalette;
  intensity?: number;
}

export function AmbientBackdrop({ palette, intensity = 1 }: Props) {
  return (
    <div className="pointer-events-none fixed inset-0 -z-10 overflow-hidden bg-obsidian">
      <div
        className="animate-aurora-1 absolute -left-24 -top-28 h-[56vmax] w-[56vmax] rounded-full blur-[120px] transition-colors duration-1000"
        style={{
          background: `radial-gradient(circle, ${palette.primary}, transparent 70%)`,
          opacity: Math.min(0.45, 0.28 * intensity),
        }}
      />
      <div
        className="animate-aurora-2 absolute -right-24 top-1/4 h-[52vmax] w-[52vmax] rounded-full blur-[130px] transition-colors duration-1000"
        style={{
          background: `radial-gradient(circle, ${palette.secondary}, transparent 70%)`,
          opacity: Math.min(0.38, 0.22 * intensity),
        }}
      />
      <div
        className="animate-aurora-1 absolute bottom-[-16%] left-1/4 h-[48vmax] w-[48vmax] rounded-full blur-[130px] transition-colors duration-1000"
        style={{
          background: `radial-gradient(circle, ${palette.tertiary}, transparent 72%)`,
          opacity: Math.min(0.3, 0.17 * intensity),
        }}
      />
      <div
        className="absolute inset-0"
        style={{
          background:
            'linear-gradient(180deg, rgba(6,8,15,0.22) 0%, rgba(6,8,15,0.42) 65%, rgba(6,8,15,0.86) 100%)',
        }}
      />
    </div>
  );
}
