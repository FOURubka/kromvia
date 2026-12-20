import { invoke } from "@tauri-apps/api/core";
import { useI18n } from "../i18n";
import type { MessageKey } from "../i18n/en";
import { useLauncher } from "../lib/launcher";

export function PreflightDialog() {
  const { t } = useI18n();
  const l = useLauncher();
  const p = l.preflight;
  if (!p) return null;
  const off = (file: string) => invoke("content_set_enabled", { instanceId: p.inst.id, file, enabled: false }).then(l.recheck, () => {});
  const clear = p.errors.length === 0;
  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-label={t("preflight.title")} onClick={l.closePreflight}>
      <section className="card onboarding update-dialog" onClick={(e) => e.stopPropagation()}>
        <h2>{clear ? t("preflight.fixed") : t("preflight.title")}</h2>
        {!clear && <p className="muted">{t("preflight.text", { name: p.inst.name })}</p>}
        <div className="update-notes">
          {p.errors.map((c, i) => (
            <div key={i} className="conflict error">
              <strong>{t(`conflicts.${c.kind}` as MessageKey, { id: c.name ?? c.id })}</strong>
              <p className="muted">{t(`conflicts.${c.kind}Text` as MessageKey, { id: c.id, name: c.name ?? c.id, wanted: c.wanted ?? "", found: c.found ?? "" })}</p>
              <ul className="conflict-files">
                {c.files.map((f) => (
                  <li key={f}>
                    <span className="path">{f}</span>
                    <button className="btn btn-ghost" onClick={() => off(f)}>
                      {t("conflicts.disable")}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
        <div className="actions">
          <button className="btn btn-ghost" onClick={l.closePreflight}>
            {t("preflight.cancel")}
          </button>
          <button className="btn" onClick={l.playAnyway}>
            {clear ? t("game.play") : t("preflight.anyway")}
          </button>
        </div>
      </section>
    </div>
  );
}
