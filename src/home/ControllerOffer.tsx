import { useEffect, useState } from "react";
import { invoke } from "@tauri-apps/api/core";
import { useI18n } from "../i18n";
import { Glyph } from "../ui/Glyph";
import { useJobs } from "../lib/jobs";
import type { Instance } from "../lib/launcher";

const PROJECT = "controlify";
const DISMISSED_KEY = "kromvia.controllerDismissed";

export function ControllerOffer({ inst }: { inst: Instance }) {
  const { t } = useI18n();
  const [missing, setMissing] = useState(false);
  const [hidden, setHidden] = useState(() => localStorage.getItem(DISMISSED_KEY) === "1");
  const [result, setResult] = useState<string | null | undefined>(undefined);
  const key = `content-${inst.id}-${PROJECT}`;
  const { jobs, started } = useJobs(key, (_, error) => setResult(error));
  const fits = inst.loader?.kind === "fabric" || inst.loader?.kind === "quilt" || inst.loader?.kind === "neoforge";

  useEffect(() => {
    setResult(undefined);
    setMissing(false);
    if (!fits || hidden) return;
    Promise.all([invoke<boolean>("gamepad_connected"), invoke<{ file: string; title: string }[]>("content_list", { instanceId: inst.id })]).then(
      ([pad, files]) => setMissing(pad && !files.some((f) => /controlify/i.test(f.file) || /controlify/i.test(f.title))),
      () => setMissing(false),
    );
  }, [inst.id, fits, hidden]);

  if (result === null) return <small className="muted">{t("controller.added")}</small>;
  if (!fits || !missing || hidden) return null;
  if (jobs[key]) return <small className="muted">{t("controller.adding")}</small>;

  const add = () =>
    invoke<number>("content_install", { instanceId: inst.id, projectId: PROJECT, kind: "mod", source: null, versionId: null, world: null }).then(
      (id) => started(key, id),
      (e) => setResult(String(e)),
    );
  const dismiss = () => {
    try {
      localStorage.setItem(DISMISSED_KEY, "1");
    } catch {}
    setHidden(true);
  };

  return (
    <div className="minimap-offer">
      <small className="muted">{t("controller.offer")}</small>
      {result && <p className="error">{result}</p>}
      <span className="actions">
        <button className="btn" onClick={add}>
          <Glyph name="device-gamepad" /> {t("controller.add")}
        </button>
        <button className="btn btn-ghost" onClick={dismiss}>
          {t("minimap.dismiss")}
        </button>
      </span>
    </div>
  );
}
