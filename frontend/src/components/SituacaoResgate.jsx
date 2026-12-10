// Selo da situação do resgate (estados do padrão State, funcionalidade 2.3).
const ESTILO = {
  SOLICITADO: 'selo-alerta',
  AGUARDANDO_UTILIZACAO: 'selo-alerta',
  CONFIRMADO: 'selo-entrada',
  CANCELADO: 'selo-neutro',
  EXPIRADO: 'selo-saida',
};

export default function SituacaoResgate({ transacao }) {
  if (!transacao.situacao) return null;
  return (
    <span className={`selo ${ESTILO[transacao.situacao] ?? 'selo-neutro'}`}>{transacao.situacaoDescricao}</span>
  );
}

/** Tipo do documento e validade, ex.: "Cupom de desconto · válido até 08/01/2027". */
export function ResumoDocumento({ transacao }) {
  if (!transacao.tipoDocumento) return null;
  const validade = transacao.dataValidade
    ? ` · válido até ${new Date(transacao.dataValidade).toLocaleDateString('pt-BR')}` : '';
  return (
    <span className="texto-suave" title={(transacao.documentoDetalhes ?? []).join('\n')}>
      {transacao.tipoDocumento}{validade}
    </span>
  );
}
