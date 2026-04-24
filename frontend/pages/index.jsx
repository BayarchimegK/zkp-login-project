import dynamic from "next/dynamic";
import LoginForm from "../components/LoginForm";

export default function Home() {
  return (
    <main
      style={{
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        height: "100vh",
      }}
    >
      <div
        style={{
          width: 420,
          padding: 24,
          border: "1px solid #ddd",
          borderRadius: 8,
        }}
      >
        <h2 style={{ marginTop: 0 }}>ZK Login</h2>
        <LoginForm />
      </div>
    </main>
  );
}
