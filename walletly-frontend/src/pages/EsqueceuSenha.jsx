import { useState } from "react";
import { Link } from "react-router-dom";
import Logo from "../assets/logo.jpg";
import { Input } from "antd";
import { requestPasswordRecovery } from "../services/authService";

export default function EsqueceuSenha() {
  const [email, setEmail] = useState("");
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setLoading(true);
    setMessage("");
    try {
      const response = await requestPasswordRecovery(email);
      setMessage(response.data.message);
      setEmail("");
    } catch {
      setMessage("Não foi possível processar a solicitação agora. Tente novamente mais tarde.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex items-center justify-center min-h-screen bg-gray-100">
      <form onSubmit={handleSubmit} className="flex flex-col bg-gray-500 w-full max-w-sm rounded-xl shadow-lg overflow-hidden">
        <img src={Logo} alt="Logo da Walletly" className="w-full h-28 object-cover" />
        <div className="flex flex-col p-8 gap-y-6">
          <h2 className="text-xl font-bold text-white text-center">Recuperar senha</h2>
          <p className="text-sm text-gray-200 text-center">Informe seu e-mail para receber um link de redefinição de senha.</p>
          <Input
            id="email"
            type="email"
            placeholder="E-mail"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
            autoComplete="email"
          />
          <button disabled={loading} type="submit" className="h-12 w-full bg-white text-gray-600 font-bold text-lg rounded-md disabled:opacity-60">
            {loading ? "Enviando..." : "Enviar link"}
          </button>
          {message && <p role="status" className="text-sm text-white text-center">{message}</p>}
          <div className="flex justify-center w-full text-sm text-white">
            <Link to="/login" className="hover:underline">Voltar para o login</Link>
          </div>
        </div>
      </form>
    </div>
  );
}
