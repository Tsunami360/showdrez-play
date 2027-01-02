package lila.security

import lila.core.perm.*

class PermissionTest extends munit.FunSuite:

  test("showdrez-play: quem pode criar transmissões"):
    assert(Permission.Relay.grants(Permission.CriarTransmissao))
    assert(Permission.StudyAdmin.grants(Permission.CriarTransmissao))
    assert(!Permission.CriarTransmissao.grants(Permission.Relay))
    assert(Permission.nonModPermissions(Permission.CriarTransmissao)) // vale sem as duas etapas

  test("Valid permission tree"):
    Permission.all.foreach: p =>
      p.alsoGrants.foreach: child =>
        assert(p.grants(child))
