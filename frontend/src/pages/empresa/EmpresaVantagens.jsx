import { useCallback, useEffect, useRef, useState } from 'react';
import { api, ApiError, urlDaApi } from '../../api';
import { useAuth } from '../../auth/AuthContext';
import { Campo, Mensagem, useFormulario, useMensagem } from '../../components/Formulario';
import { formatarMoedas } from '../../formatar';

const VAZIO = { nome: '', descricao: '', custoMoedas: '', categoria: 'PRODUTO', valorBeneficio: '', instrucoesUso: '' };

// Cada categoria gera um documento diferente no resgate (Factory Method, funcionalidade 2.4).
const CATEGORIAS = [
  { valor: 'RESTAURANTE', rotulo: 'Desconto em restaurante', documento: 'cupom de desconto' },
  { valor: 'MENSALIDADE', rotulo: 'Desconto em mensalidade', documento: 'comprovante de benefício' },
  { valor: 'PRODUTO', rotulo: 'Aquisição de produto', documento: 'voucher de retirada' },
];

export default function EmpresaVantagens() {
  const { usuario } = useAuth();
  const [vantagens, setVantagens] = useState(null);
  const [editando, setEditando] = useState(null);
  const [foto, setFoto] = useState(null);
  const [previa, setPrevia] = useState(null);
  const [salvando, setSalvando] = useState(false);
  const { valores, setValores, erros, setErros, alterar } = useFormulario(VAZIO);
  const [mensagem, mostrar] = useMensagem();
  const inputFoto = useRef();
  const formulario = useRef();

  const carregar = useCallback(async () => {
    try {
      setVantagens(await api.get(`/api/vantagens?empresaId=${usuario.id}`));
    } catch (e) {
      mostrar(e.message, 'erro');
    }
  }, [usuario.id, mostrar]);

  useEffect(() => { carregar(); }, [carregar]);

  // Libera a URL temporária da prévia da foto escolhida.
  useEffect(() => () => { if (previa?.startsWith('blob:')) URL.revokeObjectURL(previa); }, [previa]);

  function escolherFoto(evento) {
    const arquivo = evento.target.files[0] ?? null;
    setFoto(arquivo);
    setPrevia(arquivo ? URL.createObjectURL(arquivo) : urlDaApi(editando?.fotoUrl));
    setErros((e) => ({ ...e, foto: undefined }));
  }

  function modoCadastro() {
    setEditando(null);
    setValores(VAZIO);
    setErros({});
    setFoto(null);
    setPrevia(null);
    if (inputFoto.current) inputFoto.current.value = '';
  }

  function modoEdicao(vantagem) {
    setEditando(vantagem);
    setValores({
      nome: vantagem.nome, descricao: vantagem.descricao, custoMoedas: String(vantagem.custoMoedas),
      categoria: vantagem.categoria, valorBeneficio: vantagem.valorBeneficio ?? '', instrucoesUso: vantagem.instrucoesUso ?? '',
    });
    setErros({});
    setFoto(null);
    setPrevia(urlDaApi(vantagem.fotoUrl));
    if (inputFoto.current) inputFoto.current.value = '';
    formulario.current?.scrollIntoView({ behavior: 'smooth' });
  }

  async function salvar(evento) {
    evento.preventDefault();
    const dados = new FormData();
    dados.append('nome', valores.nome.trim());
    dados.append('descricao', valores.descricao.trim());
    dados.append('custoMoedas', valores.custoMoedas);
    dados.append('categoria', valores.categoria);
    dados.append('valorBeneficio', valores.valorBeneficio.trim());
    dados.append('instrucoesUso', valores.instrucoesUso.trim());
    if (foto) dados.append('foto', foto);

    setSalvando(true);
    try {
      if (editando) {
        await api.put(`/api/vantagens/${editando.id}`, dados);
        mostrar('Vantagem atualizada.');
      } else {
        await api.post('/api/vantagens', dados);
        mostrar('Vantagem cadastrada. Ela já aparece para os alunos.');
      }
      modoCadastro();
      await carregar();
    } catch (e) {
      if (e instanceof ApiError) setErros(e.campos);
      mostrar(e.message, 'erro');
    } finally {
      setSalvando(false);
    }
  }

  async function alternarDisponibilidade(vantagem) {
    try {
      await api.post(`/api/vantagens/${vantagem.id}/disponibilidade?ativa=${!vantagem.ativa}`);
      mostrar(vantagem.ativa ? 'Vantagem pausada para novos resgates.' : 'Vantagem reativada.');
      await carregar();
    } catch (e) {
      mostrar(e.message, 'erro');
    }
  }

  async function remover(vantagem) {
    if (!window.confirm(`Remover a vantagem "${vantagem.nome}"?`)) return;
    try {
      await api.delete(`/api/vantagens/${vantagem.id}`);
      if (editando?.id === vantagem.id) modoCadastro();
      mostrar('Vantagem removida.');
      await carregar();
    } catch (e) {
      mostrar(e.message, 'erro');
    }
  }

  return (
    <>
      <h1>Minhas vantagens</h1>
      <p className="subtitulo">Produtos e descontos que os alunos podem obter trocando moedas.</p>
      <Mensagem mensagem={mensagem} />

      <section className="cartao" ref={formulario}>
        <h2>{editando ? `Editando: ${editando.nome}` : 'Nova vantagem'}</h2>
        <form onSubmit={salvar} noValidate>
          <div className="form-vantagem">
            <div className="grade">
              <Campo rotulo="Nome" name="nome" largo value={valores.nome} onChange={alterar} erro={erros.nome}
                     maxLength={100} placeholder="Ex.: 20% de desconto no almoço" />
              <Campo rotulo="Descrição" name="descricao" largo erro={erros.descricao}>
                <textarea id="descricao" name="descricao" rows={3} maxLength={500} value={valores.descricao} onChange={alterar} />
              </Campo>
              <Campo rotulo="Custo (em moedas)" name="custoMoedas" type="number" min="1" step="1"
                     value={valores.custoMoedas} onChange={alterar} erro={erros.custoMoedas} />
              <Campo rotulo="Categoria" name="categoria" erro={erros.categoria}
                     dica={`No resgate, o aluno recebe um ${CATEGORIAS.find((c) => c.valor === valores.categoria)?.documento}.`}>
                <select id="categoria" name="categoria" value={valores.categoria} onChange={alterar}>
                  {CATEGORIAS.map((c) => <option key={c.valor} value={c.valor}>{c.rotulo}</option>)}
                </select>
              </Campo>
              {valores.categoria !== 'PRODUTO' && (
                <Campo rotulo={valores.categoria === 'RESTAURANTE' ? 'Desconto' : 'Valor do benefício'} name="valorBeneficio"
                       value={valores.valorBeneficio} onChange={alterar} erro={erros.valorBeneficio} maxLength={50}
                       placeholder={valores.categoria === 'RESTAURANTE' ? 'Ex.: 15%' : 'Ex.: R$ 200,00'} />
              )}
              {valores.categoria !== 'MENSALIDADE' && (
                <Campo rotulo={valores.categoria === 'PRODUTO' ? 'Instruções de retirada' : 'Instruções de uso'}
                       name="instrucoesUso" largo value={valores.instrucoesUso} onChange={alterar}
                       erro={erros.instrucoesUso} maxLength={300}
                       placeholder={valores.categoria === 'PRODUTO'
                         ? 'Ex.: Retirar no balcão da loja, de 8h às 18h' : 'Ex.: Válido de segunda a sexta, no almoço'} />
              )}
              <Campo rotulo="Foto do produto" name="foto" erro={erros.foto}
                     dica={editando ? 'Envie outra imagem só se quiser trocar a atual.' : 'JPG, PNG, GIF ou WEBP, até 5 MB.'}>
                <input id="foto" name="foto" type="file" accept="image/png,image/jpeg,image/gif,image/webp"
                       ref={inputFoto} onChange={escolherFoto} />
              </Campo>
            </div>
            <div className="previa">
              {previa ? <img src={previa} alt="Prévia da foto" /> : <span>Prévia da foto</span>}
            </div>
          </div>
          <div className="acoes">
            <button type="submit" className="btn-primario" disabled={salvando}>
              {salvando ? 'Salvando...' : editando ? 'Salvar alterações' : 'Cadastrar vantagem'}
            </button>
            {editando && <button type="button" className="btn-secundario" onClick={modoCadastro}>Cancelar edição</button>}
          </div>
        </form>
      </section>

      <section className="cartao">
        <h2>Vantagens cadastradas</h2>
        {!vantagens && <p className="vazio">Carregando...</p>}
        {vantagens?.length === 0 && <p className="vazio">Nenhuma vantagem cadastrada.</p>}
        <div className="grade-vantagens">
          {vantagens?.map((v) => (
            <article key={v.id} className="vantagem">
              {v.fotoUrl
                ? <img src={urlDaApi(v.fotoUrl)} alt={v.nome} loading="lazy" />
                : <div className="sem-foto">Sem foto</div>}
              <div className="vantagem-corpo">
                <span className={`selo ${v.ativa ? 'selo-entrada' : 'selo-neutro'}`}>
                  {v.ativa ? 'Ativa' : 'Pausada'}
                </span>{' '}
                <span className="selo selo-neutro">
                  {v.categoriaDescricao}{v.valorBeneficio ? ` · ${v.valorBeneficio}` : ''}
                </span>
                <h3>{v.nome}</h3>
                <p>{v.descricao}</p>
                <div className="vantagem-rodape">
                  <span className="preco">{formatarMoedas(v.custoMoedas)}</span>
                  <span className="acoes-linha">
                    <button type="button" className="btn-secundario btn-pequeno" onClick={() => alternarDisponibilidade(v)}>
                      {v.ativa ? 'Pausar' : 'Reativar'}
                    </button>
                    <button type="button" className="btn-secundario btn-pequeno" onClick={() => modoEdicao(v)}>Editar</button>
                    <button type="button" className="btn-perigo btn-pequeno" onClick={() => remover(v)}>Remover</button>
                  </span>
                </div>
              </div>
            </article>
          ))}
        </div>
      </section>
    </>
  );
}
