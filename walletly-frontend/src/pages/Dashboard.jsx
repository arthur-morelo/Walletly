import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import DailyBalanceChart from "../components/DailyBalanceChart";
import DailyBalanceTable from "../components/DailyBalanceTable";
import IncomeExpenseChart from "../components/IncomeExpenseChart";
import MonthlyResultsTable from "../components/MonthlyResultsTable";
import Header from "../components/Header";
import api from "../services/api";

const formatCurrency = (value) =>
  new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value ?? 0);

const Dashboard = () => {
  const [dashboard, setDashboard] = useState(null);
  const [extratos, setExtratos] = useState([]);
  const [mesSelecionado, setMesSelecionado] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const carregarDashboard = useCallback(async (mes = "") => {
    setLoading(true);
    setError("");
    try {
      const response = await api.get("/dashboard/ofx", {
        params: mes ? { mes } : undefined,
      });
      setDashboard(response.data);
      setMesSelecionado(response.data.mesSelecionado || "");
      try {
        const historyResponse = await api.get("/extratos/history");
        setExtratos(historyResponse.data || []);
      } catch {
        setExtratos([]);
      }
    } catch {
      setError("Não foi possível carregar os dados do OFX. Verifique a conexão e tente novamente.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    carregarDashboard();
  }, [carregarDashboard]);

  const handleMonthChange = (event) => {
    const month = event.target.value;
    setMesSelecionado(month);
    carregarDashboard(month);
  };

  const meses = dashboard?.meses || [];
  const temTransacoesOfx = meses.length > 0;
  const nomeMesSelecionado = meses.find((month) => month.chave === mesSelecionado)?.nome || "";

  return (
    <div className="min-h-screen bg-gray-100">
      <Header />
      <main className="container mx-auto p-8">
        {loading ? (
          <div className="flex justify-center items-center h-64" role="status">Carregando dados do OFX...</div>
        ) : error ? (
          <div className="bg-white p-6 rounded-lg shadow-md text-red-700" role="alert">{error}</div>
        ) : !temTransacoesOfx ? (
          <div className="bg-white p-6 rounded-lg shadow-md mb-8">
            <div className="bg-yellow-50 border border-yellow-200 text-yellow-800 px-4 py-3 rounded">
              {extratos.length === 0 ? (
                <>Nenhuma transação importada de OFX foi encontrada. Envie um arquivo em <Link to="/extrato" className="font-semibold underline">Extratos</Link> para preencher o dashboard.</>
              ) : (
                <>
                  Há arquivo(s) no histórico, mas nenhum lançamento OFX foi encontrado para os gráficos. Confira o status e a mensagem de processamento em <Link to="/extrato" className="font-semibold underline">Extratos</Link>.
                  {extratos[0]?.logMessage && <p className="mt-2 text-sm">Último processamento: {extratos[0].logMessage}</p>}
                </>
              )}
            </div>
          </div>
        ) : (
          <>
            <div className="bg-white p-6 rounded-lg shadow-md mb-8">
              <div className="mb-6">
                <h2 className="text-xl font-bold text-gray-800">
                  Resultado líquido importado: {formatCurrency(dashboard.resultadoLiquido)}
                </h2>
                <p className="mt-1 text-sm text-gray-500">
                  Receitas menos despesas encontradas nos lançamentos OFX importados. Este valor não representa o saldo bancário atual.
                </p>
              </div>

              <div className="flex flex-col md:flex-row md:items-center">
                <div className="w-full md:w-2/3 h-80">
                  <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                    <h3 className="text-lg font-semibold text-gray-700">
                      Resultado acumulado diário {nomeMesSelecionado && `— ${nomeMesSelecionado}`}
                    </h3>
                    <label className="flex items-center gap-2 text-sm text-gray-600">
                      Mês
                      <select
                        className="p-1 rounded-md border border-gray-300 focus:outline-none focus:ring-2 focus:ring-blue-500"
                        value={mesSelecionado}
                        onChange={handleMonthChange}
                      >
                        {meses.map((month) => (
                          <option key={month.chave} value={month.chave}>{month.nome}</option>
                        ))}
                      </select>
                    </label>
                  </div>
                  <p className="text-xs text-gray-500 mb-2">
                    O acumulado começa em zero no primeiro dia do mês e soma as receitas e despesas importadas.
                  </p>
                  <DailyBalanceChart dados={dashboard.diario || []} />
                </div>
                <div className="w-full md:w-1/3 mt-6 md:mt-0 md:ml-6">
                  <h3 className="text-lg font-semibold mb-4 text-gray-700">
                    Resultado diário {nomeMesSelecionado && `em ${nomeMesSelecionado}`}
                  </h3>
                  <DailyBalanceTable dados={dashboard.diario || []} />
                </div>
              </div>
            </div>

            <div className="bg-white p-6 rounded-lg shadow-md">
              <div className="flex flex-col md:flex-row md:items-center">
                <div className="w-full md:w-2/3 h-80">
                  <h3 className="text-lg font-semibold mb-4 text-gray-700">Receitas e despesas por mês</h3>
                  <IncomeExpenseChart dados={meses.map((month) => ({
                    name: month.nome,
                    receitas: Number(month.receitas),
                    despesas: Number(month.despesas),
                  }))} />
                </div>
                <div className="w-full md:w-1/3 mt-6 md:mt-0 md:ml-6">
                  <h3 className="text-lg font-semibold mb-4 text-gray-700">Resultado líquido mensal</h3>
                  <MonthlyResultsTable dados={meses.map((month) => ({
                    mes: month.nome,
                    valor: Number(month.valor),
                  }))} />
                </div>
              </div>
            </div>
          </>
        )}
      </main>
    </div>
  );
};

export default Dashboard;
