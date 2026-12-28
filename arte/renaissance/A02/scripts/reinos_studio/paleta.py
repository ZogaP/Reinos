"""Rampas de cor do REINOS Renaissance. Seis tons, do mais escuro ao mais claro, com desvio de matiz."""

def _r(s):
    return [tuple(bytes.fromhex(c)) + (255,) for c in s.split()]

RAMPAS = {
    # comuns
    'aco':       _r('252a40 3d4860 60708a 8fa1b3 bfccd3 edf4f2'),
    'aco_velho': _r('2b2a33 45454f 63656c 858889 a8aaa4 c9c9bd'),
    'ferro':     _r('1d1e27 32343f 4b4f5b 6b707a 91969a bcbfbb'),
    'bronze':    _r('3a1b1e 67301f 985027 c47a37 e4aa5a f8dc9c'),
    'ouro':      _r('572717 914a1b cc7f22 efb23a fbda6a fff5b9'),
    'couro':     _r('29141b 44221f 663527 8a4f31 ad7145 cc9862'),
    'carvalho':  _r('2c1a18 482c21 69432b 8b5f38 ad814c cda669'),
    'pano_azul': _r('131638 1d2a5e 2b458c 4169b4 6d98d4 a9cbee'),
    'pano_verm': _r('330d1f 5a1426 8a2030 b83a3a d9654f f0a07a'),
    'pano_cru':  _r('4a3b3a 77604f a18a6c c7b48c e2d5ae f6eed0'),
    'rubi':      _r('3a0820 7a0f2c b81f35 e84a45 ff8d6e ffe0c4'),
    'safira':    _r('10144a 1b2c8a 2b55c4 4c8ceb 8ec6fb e8faff'),
    'vazio':     _r('0e0c16 17141f 221e2b 2f2a39 403a4a 554e5e'),
    # anões
    'pedra':     _r('24242e 393b46 52555e 6d7175 8c908d b0b3a9'),
    'basalto':   _r('15151d 22232d 32343f 454852 5c6067 787d80'),
    'brasa':     _r('5a1212 a22a14 e25a1b fb972c ffcf62 fff4bd'),
    # elfos
    'ancestral': _r('2a1a24 4a2d31 70493c 9a6f4c c29a68 e4cb98'),
    'prata':     _r('2b3052 505b82 808eae b1bed1 dce6ec ffffff'),
    'folha':     _r('10302c 1a4d38 317540 5c9f47 98c557 d8ea8c'),
    'cristal':   _r('0b3547 106b70 21a78e 63dfae bdf8cf f6fff0'),
    'lua':       _r('27235c 453f96 6f6cc9 a09fe8 cfd2fa fbfbff'),
    # tritões
    'coral':     _r('4a1034 881d44 c8384c ee6858 ff9d79 ffd6b4'),
    'mare':      _r('0a2033 113f50 1b6872 2e9890 62c8b0 b9f1d5'),
    'perola':    _r('5d4a76 947fab c3b3d2 e6daec faf1f3 ffffff'),
    'agua':      _r('0b2560 134da0 1f86d4 4bc1ed a0ecf8 f1ffff'),
    'concha':    _r('5c2a3e 94495a c97a7a eaab95 f8d6b8 fff4dd'),
    'abissal':   _r('0a1024 121d3b 1d3058 2c4a7a 456ca0 6f98c4'),
    # criaturas e gente
    'musgo':     _r('16301f 25492a 3d6a31 5f8c3a 8aae48 bccf6c'),
    'flor':      _r('4a1450 7f2580 b445a8 dd76c6 f6b0de ffe6f4'),
    'pelo':      _r('231a20 3b2b2d 584039 775a49 987a5f bb9e7e'),
    'pele':      _r('5e2f2b 8d4f3d b87654 d69b70 ebbf93 f9dfba'),
    'casca':     _r('1f1820 352829 50403a 6d5a4d 8b7863 ab9a80'),
}

def cor(rampa, i):
    r = RAMPAS[rampa]
    return r[max(0, min(5, int(i)))]
