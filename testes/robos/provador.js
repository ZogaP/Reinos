// Ajuda para os robôs: responder ao pack e escolher o visual no provador de manequins.
const espera = ms => new Promise(r => setTimeout(r, ms))

function aceitarPack(bot) {
  // o servidor só abre o menu de origem depois que o cliente responde ao pedido do pack
  bot._client.on('add_resource_pack', pk => {
    const resp = (status) => bot._client.write('resource_pack_receive', { uuid: pk.uuid, result: status })
    try { resp(3); resp(4); resp(0) } catch (e) { console.log('pack resp erro', e.message) }   // aceito, baixado, carregado
  })
}

function texto(e) { try { return JSON.stringify(e.metadata) } catch { return '' } }

// procura os manequins do provador perto do robô e clica (botão direito) no que tiver o nome pedido
async function escolherNoProvador(bot, nome, ms = 10000) {
  const fim = Date.now() + ms
  while (Date.now() < fim) {
    const ms_ = Object.values(bot.entities).filter(e => e.name === 'mannequin' && e.position.distanceTo(bot.entity.position) < 8 && texto(e).includes('clique para escolher'))
    if (ms_.length >= 8) {
      const alvo = ms_.find(e => texto(e).includes(nome)) || ms_[0]
      await bot.lookAt(alvo.position.offset(0, 1, 0), true)
      bot.activateEntity(alvo)
      return { quantos: ms_.length, achou: texto(alvo).includes(nome) }
    }
    await espera(250)
  }
  return { quantos: 0, achou: false }
}

module.exports = { aceitarPack, escolherNoProvador }
