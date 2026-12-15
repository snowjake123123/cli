(function() {
  // =====================================
  // 你的接口地址（这里改成你自己的）
  // =====================================
  const CONFIG = {
    // GET_FORM_API: "http://192.168.0.149:8000/api/users/form/config/",
    // SUBMIT_API: "http://192.168.0.149:8000/api/users/form/submit",
    // TOKEN: '',
    // FIELDS:  [
    //   {"fieldName": "姓名", "fieldCode": "name", "type": "text", "required": true},
    //   {"fieldName": "手机号", "fieldCode": "phone", "type": "tel", "required": true},
    //   {"fieldName": "邮箱", "fieldCode": "email", "type": "email", "required": false},
    //   {"fieldName": "留言内容", "fieldCode": "message", "type": "textarea", "required": false}
    // ]
    SUBMIT_API: '${SUBMIT_API}',
    WEBSITE_TOKEN: '${WEBSITE_TOKEN}',
    FIELDS: JSON.parse('${FIELDS_JSON}')
  };

  // 1. 获取 formId：/api/users/widget/123 → 123
  // const currentScript = document.currentScript;
  // const src = currentScript.src;
  // 提交状态标记
  let isSubmitting = false;
  // 2. 自动加载 jQuery
  function loadJQuery(callback) {
    if (window.jQuery) return callback();
    const s = document.createElement("script");
    s.src = "https://cdn.bootcdn.net/ajax/libs/jquery/1.12.4/jquery.min.js";
    s.onload = callback;
    document.head.appendChild(s);
  }

  // 3. 注入样式（弹窗居中 + 右下角按钮）
  function addStyle() {
    const style = document.createElement("style");
    style.innerHTML = `
      .jh-website-float-btn{position:fixed;right:20px;bottom:20px;display:flex;align-items:center;border-radius: 50%;justify-content:center;font-size:24px;cursor:pointer;box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);z-index:999999 !important;}
      .jh-website-mask{position:fixed;left:0;top:0;width:100%;height:100%;background:rgba(0,0,0,0.5);z-index:999999;display:none;}
      .jh-website-dialog{position:fixed;width:450px;background:#fff;border-radius:8px;left:50%;top:50%; transform:translate(-50%,-50%);z-index:1000000 !important;box-shadow:0 2px 20px rgba(0,0,0,0.2);display:none; overflow:hidden;}
      .jh-website-dialog-header{display:flex;align-items:center;justify-content: space-between;padding:15px 20px;border-bottom:1px solid #eee;font-size:16px;font-weight:bold; color:#191B1E;}
      .jh-website-dialog-header span{line-height:15px;}
      .jh-website-dialog-header #closeBtn{cursor:pointer;}
      .jh-website-dialog-body{padding:20px}
      .jh-website-dialog-footer{padding: 0 20px 20px;}
      .jh-website-form-item .required-star{color:#F56C6C;margin-left:2px;}
      .jh-website-form-item label{display:block;font-size:14px; line-height: 20px;padding-bottom:4px; color: #191B1E; }
      .jh-website-form-item input, .jh-website-form-item textarea{width:100%;padding:6px;border:1px solid #fff;border-radius:8px;box-sizing:border-box;background-color: #F5F7F9; color:#191B1E; font-family:math; line-height: 16px;}
      .jh-website-form-item textarea{height:78px; resize:none; }
      .jh-website-form-item input:hover, .jh-website-form-item textarea:hover{border-color: #c0c4cc;}
      .jh-website-form-item input:focus, .jh-website-form-item textarea:focus{border-color: #3481E3; box-shadow: none !important; outline: none !important; outline-offset: 0px !important;}
      .jh-website-form-item .is-error { border-color: #F56C6C !important; }
      .jh-website-form-error { height:14px; line-height:14px; font-size:12px; color:#F56C6C !important; margin:0; padding-top: 2px }
      .jh-website-form-btn{padding:6px 15px;border-radius:8px;cursor:pointer;margin-left:10px}
      .jh-website-form-btn-primary{background:#007bff;color:#fff;border:none; width: 100%;display:block; margin:0 auto }
      .jh-website-form-btn-default{background:#fff;border:1px solid #ddd}
      .jh-website-global-tip{ position: fixed;top: 16px;left: 50%;transform: translateX(-50%);background: #fffbe6;color: #e6a23c;padding: 8px 20px;border-radius: 4px;box-shadow: 0 2px 8px rgba(0,0,0,.1); z-index: 9999999;display: none;}
      .jh-website-global-tip.success{background: #f0f9eb;color: #67c23a;}
      .jh-website-global-tip.error{background: #fef0f0;color: #f56c6c;}
      .jh-website-form-item textarea::-webkit-scrollbar {width: 6px;}
      .jh-website-form-item textarea::-webkit-scrollbar-thumb {background-color: rgba(0, 0, 0, 0.15);border-radius: 3px;}
      .jh-website-form-item textarea::-webkit-scrollbar-track {background: transparent; }
      .jh-website-form-btn-primary:disabled,.jh-website-form-btn-primary.disabled {background: #94c4f8 !important;cursor: not-allowed !important;}

      /* 占位符样式（可选优化） */
      .jh-website-form-item input::-webkit-input-placeholder,
      .jh-website-form-item textarea::-webkit-input-placeholder { color: #9A9A9A; font-size: 12px; font-family: math;line-height: 12px; }
      .jh-website-form-item input::-moz-placeholder,
      .jh-website-form-item textarea::-moz-placeholder { color: #9A9A9A; font-size: 12px; font-family: math; line-height: 12px; }
      .jh-website-form-item input:-ms-input-placeholder,
      .jh-website-form-item textarea:-ms-input-placeholder { color: #9A9A9A; font-size: 12px; font-family: math; line-height: 12px;}
      .jh-website-form-item input:-moz-placeholder,
      .jh-website-form-item textarea:-moz-placeholder { color: #9A9A9A; font-size: 12px; font-family: math; line-height: 12px;}
    `;
    document.head.appendChild(style);
  }
  // 统一校验方法（提交 + 失焦共用）
  function validateField($el) {
    const val = $el.val().trim();
    const label = $el.prev('label').text().replace(/\s*\*$/, '')
    const name = $el.attr('name');
    const isRequired = $el.prop('required');
    const $error = $el.next('.jh-website-form-error');

    $el.removeClass('is-error');
    $error.text('');

    if (isRequired && !val) {
      $el.addClass('is-error');
      $error.text('请输入' + label);
      return false;
    }

    if (name === 'phone' && val && !/^1[3-9]\d{9}$/.test(val)) {
      $el.addClass('is-error');
      $error.text('请输入正确的手机号');
      return false;
    }

    if (name === 'email' && val && !/^[\w\-\.]+@[\w\-]+\.[a-zA-Z]{2,}$/.test(val)) {
      $el.addClass('is-error');
      $error.text('请输入正确的邮箱');
      return false;
    }

    return true;
  }

  /**
   * @param {string} msg 提示内容
   * @param {string} type 提示类型：success/error
   * @param {number} duration 消失时间（毫秒，默认3000）
   */
  function showTip(msg, type = 'success', duration = 3000) {
    let $tip = $('.jh-website-global-tip');
    if (!$tip.length) {
      $tip = $('<div class="jh-website-global-tip"></div>').appendTo('body');
    }
    // 重置样式
    $tip.removeClass('success error');
    // 设置类型
    $tip.addClass(type);
    // 设置内容并显示
    $tip.text(msg).show();
    // 自动隐藏
    clearTimeout(window.tipTimer);
    window.tipTimer = setTimeout(() => $tip.hide(), duration);
  }

  /**
   * 纯原生生成 无横杠 UUID v4
   * @returns {string} 32位无分隔符字符串
   */
  function generateUUID() {
    const arr = new Uint8Array(16);
    crypto.getRandomValues(arr);
    // 固定版本4、变体位
    arr[6] = (arr[6] & 0x0f) | 0x40;
    arr[8] = (arr[8] & 0x3f) | 0x80;

    const hex = Array.from(arr, b => b.toString(16).padStart(2, '0'));
    // 直接拼接所有，去掉分隔符 "-"
    return hex.join('');
  }


  // 4. 渲染弹窗 + 表单
  function render(configFields) {
    let formHtml = "";
    configFields.forEach(f => {
      const req = f.required ? "required" : "";
      const type = f.type ? f.type : 'text';
      // 使用字段名称作为 placeholder
      const placeholder = `请输入${f.fieldName}`;
      const maxLength = f.length ? f.length : 100;
      const labelHtml = f.required ? `${f.fieldName}<span class="required-star">*</span>` : f.fieldName;
      if (f.fieldCode === 'message') {
        formHtml += `
        <div class="jh-website-form-item">
          <label>${labelHtml}</label>
          <textarea name="${f.fieldCode}" ${req}  maxlength="${maxLength}" placeholder="${placeholder}"></textarea>
          <div class="jh-website-form-error"></div>  <!-- 错误提示 -->
        </div>`;
      } else {
        formHtml += `
        <div class="jh-website-form-item">
          <label>${labelHtml}</label>
          <input type="${type}" name="${f.fieldCode}" ${req}  maxlength="${maxLength}" placeholder="${placeholder}">
          <div class="jh-website-form-error"></div>  <!-- 错误提示 -->
        </div>`;
      }
    });

    const dom = `
    <div class="jh-website-float-btn" id="openBtn">
      <svg xmlns="http://www.w3.org/2000/svg" width="60" height="60" viewBox="0 0 46 46">
        <g id="组_9901" data-name="组 9901" transform="translate(-1856 -752)">
          <path id="路径_1105" data-name="路径 1105" d="M23,0A23,23,0,1,1,0,23,23,23,0,0,1,23,0Z" transform="translate(1856 752)" fill="#386bff"/>
          <path id="路径_1113" data-name="路径 1113" d="M2.172-3.72H3.684v1.488c-.516.084-1.032.168-1.512.24ZM3.684-8.568V-7.08H2.172V-8.568ZM2.172-6.156H3.684v1.512H2.172Zm3.42,4.6L5.52-2.52l-.876.144V-8.568h.468V-9.576H.588v1.008h.588v6.732c-.252.036-.492.072-.708.1L.7-.7c.84-.156,1.884-.336,2.988-.516V.948h.96v-2.34Zm5.844-2.064V-4.632H8.664c.012-.156.012-.312.012-.456v-1.5H11.04v-1.02H9.54c.372-.564.792-1.272,1.164-1.944l-1.14-.312A13.4,13.4,0,0,1,8.4-7.608H6.948L7.86-8.1A7.9,7.9,0,0,0,6.672-9.876l-.912.444A8.539,8.539,0,0,1,6.924-7.608H5.472v1.02H7.548v1.476c0,.144,0,.312-.012.48H5.2v1.008H7.44A5.4,5.4,0,0,1,4.728.264a4.019,4.019,0,0,1,.828.792,6.519,6.519,0,0,0,2.6-3.108A5.974,5.974,0,0,0,10.86.924a3.823,3.823,0,0,1,.732-.912A5.571,5.571,0,0,1,8.6-3.624Zm4.524.96a8.823,8.823,0,0,1-2.5,2.2,6.113,6.113,0,0,1,.972.744,12.622,12.622,0,0,0,2.652-2.544ZM22.116-3.6a8.058,8.058,0,0,1,.792,1.068l.876-.54a16.491,16.491,0,0,0-2.376-2.676l-.852.444c.276.264.552.552.84.852l-4.536.3a28.733,28.733,0,0,0,4.992-3.1l-.828-.72c-.564.468-1.188.924-1.8,1.344l-2.688.144a19.447,19.447,0,0,0,2.3-1.968,34.232,34.232,0,0,0,4.188-.66l-.8-.912a52.23,52.23,0,0,1-8.244.912,3.459,3.459,0,0,1,.276.972c.972-.036,1.992-.1,3.036-.18a13.938,13.938,0,0,1-1.764,1.5,2.4,2.4,0,0,1-.888.456,8.311,8.311,0,0,1,.312.984,12.722,12.722,0,0,1,2.82-.3,22.4,22.4,0,0,1-2.088,1.152,5.822,5.822,0,0,1-1.656.648c.12.3.276.816.336,1.008a18.814,18.814,0,0,1,3.876-.444v2.9c0,.144-.048.18-.24.192S17.112-.2,16.44-.24A3.943,3.943,0,0,1,16.86.852,5.979,5.979,0,0,0,18.8.672c.444-.168.576-.48.576-1.056V-3.4Zm-1.86,1.464A20.914,20.914,0,0,1,22.968.288l.972-.66a22.122,22.122,0,0,0-2.784-2.352ZM11.112,6.212A11.5,11.5,0,0,0,9.264,4.256l-.84.576A10.668,10.668,0,0,1,10.212,6.86ZM9.84,8.924A10.094,10.094,0,0,1,8.472,10.88,23.042,23.042,0,0,1,8.04,8.444h3.288V7.388H7.92c-.1-1.056-.144-2.2-.132-3.348H6.636c.012,1.14.06,2.268.156,3.348H4.248V5.5A18.268,18.268,0,0,0,6.228,5l-.78-.936A30.012,30.012,0,0,1,.708,5.108a3.938,3.938,0,0,1,.348.924c.648-.084,1.356-.18,2.064-.3V7.388H.7V8.444H3.12v1.9c-1,.192-1.92.36-2.628.48L.8,11.936c.684-.144,1.464-.312,2.316-.492V13.58c0,.192-.072.252-.288.264s-.9.012-1.632-.012a4.6,4.6,0,0,1,.42,1.128,5.859,5.859,0,0,0,2.052-.216c.42-.18.576-.5.576-1.164V11.192c.7-.144,1.4-.312,2.088-.468l-.084-1-2,.4V8.444H6.9a20.435,20.435,0,0,0,.636,3.36A11.83,11.83,0,0,1,4.764,13.64a4.788,4.788,0,0,1,.768.9,13,13,0,0,0,2.376-1.62C8.436,14.2,9.144,15,10.056,15c.972,0,1.344-.552,1.536-2.592a2.563,2.563,0,0,1-.936-.624c-.06,1.488-.2,2.076-.492,2.076-.492,0-.96-.672-1.356-1.788a12.1,12.1,0,0,0,2.028-2.724ZM15.336,4a14.017,14.017,0,0,1-2.2,4.728,7.169,7.169,0,0,1,.576,1.188,8,8,0,0,0,.672-1v6.024h1.056V6.86a23.605,23.605,0,0,0,.936-2.568Zm1.356,10.944h1.092V6.428H16.692Zm.5-10.524a15.219,15.219,0,0,1,1.392,2.328L19.5,6.2a16.224,16.224,0,0,0-1.44-2.256Zm6.588-.072H19.608V5.36H22.68v8.268c0,.192-.06.264-.264.264-.18.012-.828.024-1.452-.012a3.818,3.818,0,0,1,.348,1.044,5.208,5.208,0,0,0,1.944-.2c.4-.168.528-.48.528-1.08Z" transform="translate(1866 773)" fill="#fff"/>
        </g>
      </svg>
    </div>
    <div class="jh-website-mask" id="jh-website-mask"></div>
    <div class="jh-website-dialog" id="jh-website-dialog">
      <div class="jh-website-dialog-header">
        <span>在线留言 </span>
        <div id="closeBtn">
          <svg id="组_7578" data-name="组 7578" xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 14 14">
            <path id="guanbi-4" d="M135.723,147.073l4.409-4.463a.589.589,0,0,0,0-.822l-.024-.024a.573.573,0,0,0-.812,0l-4.409,4.469-4.409-4.469a.572.572,0,0,0-.812,0l-.024.024a.578.578,0,0,0,0,.822l4.409,4.463-4.409,4.463a.589.589,0,0,0,0,.822l.024.024a.572.572,0,0,0,.812,0l4.409-4.463,4.409,4.463a.572.572,0,0,0,.812,0l.024-.024a.589.589,0,0,0,0-.822Z" transform="translate(-127.786 -139.977)" fill="#191b1e"/>
            <rect id="矩形_6422" data-name="矩形 6422" width="14" height="14" fill="none"/>
          </svg>
        </div>
      </div>
      <div class="jh-website-dialog-body">${formHtml}</div>
      <div class="jh-website-dialog-footer">
        <button class="jh-website-form-btn jh-website-form-btn-primary" id="submitBtn">提交</button>
      </div>
    </div>`;

    const div = document.createElement("div");
    div.innerHTML = dom;
    document.body.appendChild(div);
    const $formFields = $(".jh-website-form-item input, .jh-website-form-item textarea");
    const $mask = $("#jh-website-mask");
    const $dialog = $("#jh-website-dialog");
    const $submitBtn = $("#submitBtn");
    const originBtnText = "提交"; // 保存原始按钮文字

    // 事件
    $("#openBtn").click(() => { $mask.show(); $dialog.show(); });
    $("#closeBtn").click(() => {
      $mask.hide();
      $dialog.hide();
      // 2. 关闭后清空输入值和错误
      $formFields.val("").removeClass('is-error');
      $('.jh-website-form-error').text('');
    });

    // 1. 输入时自动去空格 + 清除错误
    $(document).on('input', $formFields, function() {
      $(this).val($(this).val().trim()); // 去前后空格
      $(this).removeClass('is-error').next('.jh-website-form-error').text('');
    });

    // 2. 失焦校验
    $formFields.on('blur', function() {
      validateField($(this));
    });

    // 提交
    $submitBtn.click(() => {
      const data = {  };
      let valid = true;
      $formFields.each(function(){
        if (!validateField($(this))) {
          valid = false;
        }
      });
      if (!valid) return;
      isSubmitting = true;
      $submitBtn.prop("disabled", true).text("提交中...");
      $formFields.each(function () {
        data[$(this).attr('name')] = $(this).val().trim();
      });
      const params = Object.assign({} , data, { leadId: generateUUID() })
      $.ajax({
        url: CONFIG.SUBMIT_API,
        type: "POST",
        contentType: "application/json; charset=utf-8",
        headers: {
          "Authorization": "Bearer " + CONFIG.WEBSITE_TOKEN
        },
        data: JSON.stringify(params),
        success: function(res) {
          isSubmitting = false;
          $submitBtn.prop("disabled", false).text(originBtnText);
          if(res.code === "0") {
            showTip("提交成功！", "success");
            $mask.hide();
            $dialog.hide();
            $formFields.val("").removeClass('is-error');
            $('.jh-website-form-error').text('');
          }else {
            showTip(`${res.message}`, "error");
          }

        },
        error: function(res) {
          isSubmitting = false;
          $submitBtn.prop("disabled", false).text(originBtnText);
          showTip(res.responseJSON.message, "error");
        }
      });
    });
    // 输入时清除错误
    $(document).on('input', '.jh-website-form-item input, .jh-website-form-item textarea', function(){
      $(this).removeClass('is-error').next('.jh-website-form-error').text('');
    });
  }

  // 启动
  loadJQuery(() => {
    addStyle();
    // $.getJSON(CONFIG.GET_FORM_API + formId, (res) => {
    //   if (res.code === 200) render(res.data);
    // });
    render(CONFIG.FIELDS);

  });
})();
