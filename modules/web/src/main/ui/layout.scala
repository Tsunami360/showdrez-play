package lila.web
package ui

import play.api.i18n.Lang
import scalalib.model.Language

import lila.core.i18n.I18nModule
import lila.core.report.ScoreThresholds
import lila.ui.*
import lila.ui.ScalatagsTemplate.{ *, given }

final class layout(helpers: Helpers, assetHelper: lila.web.ui.AssetFullHelper)(
    popularAlternateLanguages: List[Language],
    reportScoreThreshold: () => ScoreThresholds,
    reportScore: () => Int
):
  import helpers.{ *, given }
  import assetHelper.{ defaultCsp, netConfig, webSocketConfig, cashTag, siteName }

  val doctype = raw("<!DOCTYPE html>")
  def htmlTag(using lang: Lang) = html(st.lang := lang.code, dir := isRTL(lang).option("rtl"))
  val topComment = raw("""<!-- showdrez.com: https://github.com/Tsunami360/showdrez-play (AGPL-3.0) -->""")
  val charset = raw("""<meta charset="utf-8">""")
  val viewport = raw:
    """<meta name="viewport" content="width=device-width, initial-scale=1, minimum-scale=1, viewport-fit=cover">"""
  def metaCsp(csp: ContentSecurityPolicy): Frag = raw:
    s"""<meta http-equiv="Content-Security-Policy" content="${lila.web.ContentSecurityPolicy.render(csp)}">"""
  def metaCsp(csp: Option[ContentSecurityPolicy])(using Context, Option[Nonce]): Frag =
    metaCsp(csp.getOrElse(defaultCsp))
  def systemThemeScript(nonce: Option[Nonce], isTransparent: Boolean = false) =
    embedJsUnsafe(
      "if (window.matchMedia('(prefers-color-scheme: light)')?.matches) {" +
        "document.documentElement.classList.add('light');" +
        "}" +
        isTransparent.so("document.documentElement.classList.add('transp');")
    )(nonce)
  val noTranslate = raw("""<meta name="google" content="notranslate">""")
  // showdrez-play: prova de posse do site no Google Search Console (público, não é segredo); só na página inicial
  val googleSiteVerification = raw:
    """<meta name="google-site-verification" content="I5JDMrmyn9xlfBdOOeA4djZgpLHGNTOrDCcAeXcTqKI" />"""

  private def fontPreload(path: String) = preload(assetPath(s"font/$path"), "font", true, "font/woff2".some)

  def fontsPreload(using ctx: Context) = frag(
    fontPreload("lichess.woff2"),
    fontPreload("noto-sans-latin.woff2"),
    fontPreload("roboto-latin.woff2"),
    ctx.pref.pieceNotationIsLetter.not.option(fontPreload("lichess-chess.woff2"))
  )

  def allNotifications(challenges: Int, notifs: Int)(using Translate) =
    val challengeTitle = trans.challenge.challengesX.txt(challenges)
    val notifTitle = trans.site.notificationsX.txt(notifs)
    frag(
      div(
        button(id := "challenge-toggle", cls := "toggle link", tpe := "button")(
          span(
            title := challengeTitle,
            role := "status",
            aria.label := challengeTitle,
            cls := "data-count",
            dataCount := challenges.toString,
            dataIcon := Icon.Swords
          )
        ),
        div(id := "challenge-app", cls := "dropdown")
      ),
      div(
        button(id := "notify-toggle", cls := "toggle link", tpe := "button")(
          span(
            title := notifTitle,
            role := "status",
            aria.label := notifTitle,
            cls := "data-count",
            dataCount := notifs.toString
          )(icons.`bell-outline`.svg)
        ),
        div(id := "notify-app", cls := "dropdown")
      )
    )

  private def friendBox(using Translate) =
    val titleTxt = trans.site.friends.txt()
    div(id := "friend_box"):
      button(
        tpe := "button",
        cls := "friend_box_button toggle link",
        title := titleTxt,
        aria.label := titleTxt
      )(icons.friends.svg)

  def clinput(using ctx: Context) =
    val label = trans.search.search.txt()
    div(id := "clinput")(
      a(cls := "link")(icons.search.svg),
      input(
        spellcheck := "false",
        autocomplete := ctx.blind.toString,
        aria.label := label,
        placeholder := label,
        enterkeyhint := "search"
      )
    )

  // showdrez-play: instalar o site como app. Escondido até ui/site/src/instalarApp.ts ver que cabe mostrar.
  private def instalarApp(using Translate) =
    button(
      tpe := "button",
      cls := "instalar-app instalar-app--topo instalar-app__abrir",
      title := tres("Instalar o app do Showdrez", "Install the Showdrez app", "Instalar la app de Showdrez"),
      aria.label := tres(
        "Instalar o app do Showdrez",
        "Install the Showdrez app",
        "Instalar la app de Showdrez"
      )
    )(
      raw:
        """<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3v11M7.5 10l4.5 4.5 4.5-4.5M4 16v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3"/></svg>"""
      ,
      span(tres("Instalar", "Install", "Instalar"), span(cls := "instalar-app__resto")(" app"))
    )

  val warnNoAutoplay =
    div(id := "warn-no-autoplay")(
      a(dataIcon := Icon.Mute, targetBlank, href := s"${routes.Main.faq}#autoplay")
    )

  def botImage = img(
    src := staticAssetPath("images/icons/bot.webp"),
    title := "Robot chess",
    style := "display:inline;width:34px;height:34px;vertical-align:top;margin-right:5px;vertical-align:text-top"
  )

  val manifests = raw("""<link rel="manifest" href="/manifest.json">""")
  val noRobots = raw("""<meta content="noindex,nofollow" name="robots">""")

  // showdrez-play: o Google só mostra ícone quadrado, múltiplo de 48px e de endereço estável; por isso os PNG
  // com endereço completo. O SVG fica por último, com id, porque ui/round/src/title.ts troca o href dele.
  val favicons = raw:
    List(48, 192)
      .map: size =>
        s"""<link rel="icon" type="image/png" sizes="${size}x$size" href="$netBaseUrl/assets/logo/lichess-favicon-$size.png">"""
      .mkString +
      """<link rel="apple-touch-icon" href="/assets/apple-touch-icon.png">""" + // showdrez-play: app no iPhone
      """<link id="favicon" rel="icon" type="image/svg+xml" sizes="any" href="/assets/logo/lichess-favicon.svg">"""

  def blindModeForm(using ctx: Context) = raw:
    val btnText =
      if ctx.blind
      then trans.site.disableBlindMode.txt()
      else s"${trans.site.accessibility.txt()} - ${trans.site.enableBlindMode.txt()}"
    def tutorialLink = ctx.blind.so:
      val url = routes.Cms.lonePage(lila.core.id.CmsPageKey("blind-mode-tutorial"))
      s"""&nbsp;-&nbsp;${a(href := url)("Blind mode tutorial")}"""

    s"""<form id="blind-mode" action="${routes.Main.toggleBlindMode}" method="POST"><input type="hidden" name="enable" value="${
        if ctx.blind then 0 else 1
      }"><input type="hidden" name="redirect" value="${ctx.req.path}"><button id="nvui-button" type="submit">$btnText</button>$tutorialLink</form>"""

  def zenZone(using Translate) = spaceless:
    s"""
<div id="zenzone">
  <a href="/" class="zen-home"></a>
  <a data-icon="${Icon.Checkmark}" id="zentog" class="text fbt active">${trans.preferences.zenMode
        .txt()}</a>
</div>"""

  def dasher(me: User) =
    div(cls := "dasher")(
      button(id := "user_tag", cls := "toggle link")(me.username),
      div(id := "dasher_app", cls := "dropdown")
    )

  def anonDasher(using ctx: Context) =
    val prefs = trans.preferences.preferences.txt()
    frag(
      div(cls := "signin-or-signup")(
        a(
          href := s"${routes.Auth.login.url}?referrer=${ctx.req.path}",
          cls := "button button-empty signin",
          testId("login")
        )(
          trans.site.signIn()
        ),
        a(href := routes.Auth.signup, cls := "button signup")(trans.site.signUp())
      ),
      div(cls := "dasher")(
        button(cls := "toggle anon link", title := prefs, aria.label := prefs, dataIcon := Icon.Gear),
        div(id := "dasher_app", cls := "dropdown")
      )
    )

  def sitePreload(i18nMods: List[I18nModule.Selector], modules: EsmList)(using ctx: Context) =
    val i18nModules = i18nMods.map(mod => s"i18n/${mod(I18nModule)}.${ctx.lang.code}")
    scriptsPreload(i18nModules ::: "site" :: modules.map(_.map(_.key)).flatten)

  def scriptsPreload(keys: List[String]) =
    frag(cashTag, assetHelper.manifest.jsAndDeps("manifest" :: keys).map(jsTag))

  private def jsTag(name: String): Frag =
    script(tpe := "module", src := staticCompiledPath(name))

  def modulesInit(modules: EsmList, nonce: Optionce) =
    modules.flatMap(_.map(_.init(nonce))) // in body

  def inlineJs(nonce: Nonce, modules: EsmList = Nil): Frag =
    val code =
      (Esm("site").some :: modules)
        .flatMap(_.flatMap(m => assetHelper.manifest.inlineJs(m.key).map(js => s"(function(){${js}})()")))
        .mkString(";")
    embedJsUnsafe(code)(nonce.some)

  private def hrefLang(langStr: String, path: String) =
    s"""<link rel="alternate" hreflang="$langStr" href="$netBaseUrl$path"/>"""

  def hrefLangs(path: LangPath) = raw:
    val pathEnd = if path.value == "/" then "" else path.value
    hrefLang("x-default", path.value) + hrefLang("en", path.value) +
      popularAlternateLanguages.map { l =>
        hrefLang(l.value, s"/$l$pathEnd")
      }.mkString

  def pageZoom(using ctx: Context): Int = {
    def oldZoom = ctx.req.session.get("zoom2").flatMap(_.toIntOption).map(_ - 100)
    ctx.req.cookies
      .get("zoom")
      .map(_.value)
      .flatMap(_.toIntOption)
      .orElse(oldZoom)
      .filter(0 <=)
      .filter(100 >=)
  } | 80

  def dailyNewsAtom(using Translate) = (routes.Feed.atom, trans.site.lichessUpdates.txt())
  def atomLinkTag(call: Call, title: String) =
    link(href := call, st.title := title, tpe := "application/atom+xml", rel := "alternate")

  val dataVapid = attr("data-vapid")
  def dataSocketDomains = attr("data-socket-domains") := webSocketConfig.mainDomains.get().value.mkString(",")
  val dataNonce = attr("data-nonce")
  val dataAnnounce = attr("data-announce")
  val dataSoundSet = attr("data-sound-set")
  val dataTheme = attr("data-theme")
  val dataDirection = attr("data-direction")
  val dataBoard = attr("data-board")
  val dataPieceSet = attr("data-piece-set")
  val dataBoard3d = attr("data-board3d")
  val dataPieceSet3d = attr("data-piece-set3d")
  val dataAssetUrl = attr("data-asset-url") := netConfig.baseUrl
  val dataAssetVersion = attr("data-asset-version")

  val spinnerMask = raw:
    """<svg width="0" height="0"><mask id="spinner-mask"><rect x="-2" y="-2" width="54" height="54" fill="#fff"/></mask></svg>"""

  val networkAlert = a(id := "network-status", cls := "link text", dataIcon := Icon.ChasingArrows)

  private val spaceRegex = """\s{2,}+""".r
  def spaceless(html: String) = raw(spaceRegex.replaceAllIn(html.replace("\\n", ""), ""))

  def lichessFontFaceCss = spaceless:
    s"""
<style>
  @font-face {
    font-family: 'lichess';
    font-display: block;
    src: url('${assetPath("font/lichess.woff2")}') format('woff2')
  }
</style>"""

  def bottomHtml = frag(
    Option.when(webSocketConfig.mainDomains.get().value.nonEmpty)(networkAlert),
    spinnerMask,
    label(id := "mselect-fullscreen-mask", cls := "fullscreen-mask mselect__fullscreen-mask")
  )

  object siteHeader:

    private val topnavToggle = spaceless:
      """
<input type="checkbox" id="tn-tg" class="topnav-toggle fullscreen-toggle" autocomplete="off" aria-label="Navigation">
<label for="tn-tg" class="fullscreen-mask"></label>
<label for="tn-tg" class="hbg"><span class="hbg__in"></span></label>"""

    private def privileges(using Context) =
      if Granter.opt(_.SeeReport) then
        val threshold = reportScoreThreshold()
        val maxScore = reportScore()
        a(
          cls := List(
            "link data-count report-maxScore link-center" -> true,
            "report-maxScore--high" -> (maxScore > threshold.high),
            "report-maxScore--low" -> (maxScore <= threshold.mid)
          ),
          title := "Moderation",
          href := routes.Report.list,
          dataCount := maxScore,
          dataIcon := Icon.Agent
        ).some
      else if Granter.opt(_.PublicChatView) then
        a(
          cls := "link",
          title := "Moderation",
          href := routes.Mod.publicChat,
          dataIcon := Icon.Agent
        ).some
      else
        (Granter.opt(_.Pages) || Granter.opt(_.ManageEvent)).option(
          a(
            cls := "link",
            title := "Content",
            href := Granter.opt(_.Pages).option(routes.Cms.index).orElse(routes.Event.manager().some),
            dataIcon := Icon.InkQuill
          )
        )

    private def teamRequests(nb: Int)(using Translate) =
      Option.when(nb > 0):
        a(
          cls := "link data-count link-center",
          href := routes.Team.requests,
          dataCount := nb,
          dataIcon := Icon.Group,
          title := trans.team.teams.txt()
        )

    private val siteNameFrag: Frag =
      if siteName == "lichess.org" then frag("lichess", span(".org"))
      else frag(siteName)

    def apply(
        zenable: Boolean,
        playing: Boolean, // showdrez-play
        isAppealUser: Boolean,
        challenges: Int,
        notifications: Int,
        error: Boolean,
        topnav: Frag
    )(using ctx: PageContext) =
      header(id := "top")(
        div(cls := "site-title-nav")(
          (!isAppealUser).option(topnavToggle),
          a(cls := "site-title", href := langHref("/"), testId("site-title"))(
            if ctx.kid.yes then span(title := trans.site.kidMode.txt(), cls := "kiddo")(":)")
            else ctx.isBot.option(botImage),
            div(cls := "site-icon", dataIcon := Icon.Logo),
            div(cls := "site-name")(siteNameFrag)
          ),
          (!isAppealUser).option(
            frag(
              topnav // showdrez-play: sem o link "Doação" do Lichess
            )
          ),
          ctx.blind.option(h2("Navigation"))
        ),
        div(cls := "site-buttons")(
          warnNoAutoplay,
          (!isAppealUser).option(clinput),
          (!isAppealUser && !playing).option(instalarApp),
          privileges,
          teamRequests(ctx.teamNbRequests),
          if isAppealUser then
            postForm(action := routes.Auth.logout):
              submitButton(cls := "button button-red link")(trans.site.logOut())
          else
            ctx.me
              .map: me =>
                frag(
                  me.enabled.yes.option(friendBox),
                  allNotifications(challenges, notifications),
                  dasher(me)
                )
              .getOrElse:
                error.not.option(anonDasher)
        )
      )

  def justRunJs(js: Frag) =
    frag(doctype, html(st.body(script(tpe := "text/javascript")(js))))

  private val rtlCache = scala.collection.concurrent.TrieMap.empty[Lang, Boolean]

  private def isRTL(lang: Lang): Boolean =
    rtlCache.getOrElseUpdate(
      lang,
      lang.locale
        .getDisplayName(lang.locale)
        .headOption
        .map(_.getDirectionality)
        .exists: dir =>
          dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
    )
