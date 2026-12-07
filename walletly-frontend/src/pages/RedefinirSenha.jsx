import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import Logo from "../assets/logo.jpg";
import { Input } from "antd";
import { resetPassword } from "../services/authService";

export default function RedefinirSenha() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get("token") || "";
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setMessage("");
    if (!token) {
      setMessage("O link está incompleto. Solicite uma nova recuperação de senha.");
      return;
    }
    if (password !== confirmation) {
      setMessage("As senhas não coincidem.");
      return;
    }

    setLoading(true);
    try {
      const response = await resetPassword(token, password);
      setMessage(response.data.message);
      setSuccess(true);
    } catch (error) {
      setMessage(error.response?.data?.message || error.response?.data || "Link inválido ou expirado. Solicite uma nova recuperação.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex items-center justify-center min-h-screen bg-gray-100">
      <form onSubmit={handleSubmit} className="flex flex-col bg-gray-500 w-full max-w-sm rounded-xl shadow-lg overflow-hidden">
        <img src={Logo} alt="Logo da Walletly" className="w-full h-28 object-cover" />
        <div className="flex flex-col p-8 gap-y-5">
          <h2 className="text-xl font-bold text-white text-center">Criar nova senha</h2>
          <Input.Password
            placeholder="Nova senha (mínimo 8 caracteres)"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            minLength={8}
            maxLength={72}
            required
            autoComplete="new-password"
            disabled={success}
          />
          <Input.Password
            placeholder="Confirme a nova senha"
            value={confirmation}
            onChange={(event) => setConfirmation(event.target.value)}
            minLength={8}
            maxLength={72}
            required
            autoComplete="new-password"
            disabled={success}
          />
          {!success && <button disabled={loading} type="submit" className="h-12 w-full bg-white text-gray-600 font-bold text-lg rounded-md disabled:opacity-60">{loading ? "Salvando..." : "Redefinir senha"}</button>}
          {message && <p role="status" className="text-sm text-white text-center">{message}</p>}
          <div className="flex justify-center w-full text-sm text-white">
            <Link to="/login" className="hover:underline">Ir para o login</Link>
          </div>
        </div>
      </form>
    </div>
  );
}
