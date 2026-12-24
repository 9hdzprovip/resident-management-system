/** Logo Skyline vẽ lại dạng vector từ public/logo.jpg, đổi màu theo `currentColor`. */
function LogoMark({ size = 40 }) {
  return (
    <svg
      className="icon"
      width={size}
      height={size}
      viewBox="482 482 968 968"
      fill="currentColor"
      aria-hidden="true"
    >
      <path d="M965 486 1162 619h3v327l-29-21V634L993 537v131l-96 57V552Z" />
      <path d="M502 1434Q615 1399 726 1374V1083L783 1029H908L842 1091V1350Q890 1342 938 1336V772L813 855V990H785V839H788L966 721 1079 800V954L1001 991V1330Q1053 1326 1104 1327V1262L1254 1343C1340 1363 1403 1402 1429 1446C1290 1375 980 1370 502 1434Z" />
      <path d="M1104 945 1258 1035V1084L1104 1000ZM1104 1031 1258 1115V1161L1104 1077ZM1104 1108 1258 1191V1238L1104 1155ZM1104 1185 1258 1269V1315L1104 1232Z" />
    </svg>
  );
}

export default LogoMark;
