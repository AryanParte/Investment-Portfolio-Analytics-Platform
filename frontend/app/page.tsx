import type { Metadata } from "next";
import { Dashboard } from "./components/Dashboard";

export const metadata: Metadata = {
  title: "Portfolio Intelligence",
  description: "Real-time investment portfolio analytics and risk monitoring.",
};

export default function Home() {
  return <Dashboard />;
}

