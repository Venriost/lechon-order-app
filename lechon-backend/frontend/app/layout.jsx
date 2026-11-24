import './globals.css';

export const metadata = { title: 'Lechon orders', description: 'Order whole roasted lechon. Price is quoted after review.' };
export const viewport = { width: 'device-width', initialScale: 1 };

export default function RootLayout({ children }) {
  return <html lang="en"><body>{children}</body></html>;
}
