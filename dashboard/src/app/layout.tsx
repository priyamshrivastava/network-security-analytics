import type { Metadata } from "next";
import { Plus_Jakarta_Sans, JetBrains_Mono } from "next/font/google";
import "./globals.css";

const plusJakartaSans = Plus_Jakarta_Sans({
  variable: "--font-sans",
  subsets: ["latin"],
});

const jetbrainsMono = JetBrains_Mono({
  variable: "--font-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "AI Network Anomaly Monitor",
  description: "High-fidelity bio-digital quantum security platform.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark h-full">
      <body
        className={`${plusJakartaSans.variable} ${jetbrainsMono.variable} font-sans min-h-full bg-[#0D0E12] text-[#EDEDED] antialiased`}
      >
        {children}
      </body>
    </html>
  );
}
