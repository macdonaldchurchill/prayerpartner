/** The Prayer Partner mark. White ring of space so it reads on any picture. */
export function Logo({ className }: { className?: string }) {
  return (
    <svg viewBox="-60 -60 1302 1302" className={className} role="img" aria-label="Prayer Partner">
      <circle cx="591" cy="591" r="650" fill="#fff" />
      <circle cx="591" cy="591" r="591" fill="#012c6f" />
      <path fill="#fff" d="M538 227h110v201h204v108H648v434H538V536H330V428h208z" />
    </svg>
  );
}
